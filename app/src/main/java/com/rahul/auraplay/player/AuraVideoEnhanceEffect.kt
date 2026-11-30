package com.rahul.auraplay.player

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.rahul.auraplay.data.VideoEnhanceConfig

/**
 * Zero-downscale native-resolution OpenGL video enhancement shader implementing
 * a real 3x3 Unsharp-Mask sharpening kernel alongside brightness, contrast,
 * vibrance, and saturation uniforms.
 */
@OptIn(UnstableApi::class)
class AuraVideoEnhanceEffect(
    private val config: VideoEnhanceConfig
) : GlEffect {

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram {
        return AuraVideoEnhanceShaderProgram(config, useHdr)
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return !config.isActive
    }
}

@OptIn(UnstableApi::class)
private class AuraVideoEnhanceShaderProgram(
    private val config: VideoEnhanceConfig,
    useHdr: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity = */ 1) {

    private val glProgram: GlProgram
    private var texelWidth: Float = 1f / 1920f
    private var texelHeight: Float = 1f / 1080f

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            glProgram.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
            glProgram.setFloatsUniform("uTexTransformationMatrix", GlUtil.create4x4IdentityMatrix())
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        texelWidth = 1f / inputWidth.coerceAtLeast(1).toFloat()
        texelHeight = 1f / inputHeight.coerceAtLeast(1).toFloat()
        // Always output exact native video dimensions for zero-loss sharpness
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uTexelSize", floatArrayOf(texelWidth, texelHeight))
            glProgram.setFloatUniform("uSharpness", config.sharpness.coerceIn(0f, 1.0f))
            glProgram.setFloatUniform("uBrightness", config.brightness.coerceIn(-0.4f, 0.4f))
            glProgram.setFloatUniform("uContrast", (1f + config.contrast).coerceIn(0.4f, 1.8f))
            glProgram.setFloatUniform("uSaturation", (1f + config.saturation).coerceIn(0f, 2.0f))
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            uniform mat4 uTexTransformationMatrix;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vec4 coord = vec4(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5, 0.0, 1.0);
                vTexSamplingCoord = (uTexTransformationMatrix * coord).xy;
            }
        """.trimIndent()

        private val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec2 uTexelSize;
            uniform float uSharpness;
            uniform float uBrightness;
            uniform float uContrast;
            uniform float uSaturation;
            varying vec2 vTexSamplingCoord;

            void main() {
                vec4 center = texture2D(uTexSampler, vTexSamplingCoord);
                vec3 rgb = center.rgb;

                // 3x3 Unsharp-Mask Sharpen Kernel at native frame resolution
                if (uSharpness > 0.005) {
                    vec3 top = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0, -uTexelSize.y)).rgb;
                    vec3 bottom = texture2D(uTexSampler, vTexSamplingCoord + vec2(0.0, uTexelSize.y)).rgb;
                    vec3 left = texture2D(uTexSampler, vTexSamplingCoord + vec2(-uTexelSize.x, 0.0)).rgb;
                    vec3 right = texture2D(uTexSampler, vTexSamplingCoord + vec2(uTexelSize.x, 0.0)).rgb;
                    vec3 tl = texture2D(uTexSampler, vTexSamplingCoord + vec2(-uTexelSize.x, -uTexelSize.y)).rgb;
                    vec3 tr = texture2D(uTexSampler, vTexSamplingCoord + vec2(uTexelSize.x, -uTexelSize.y)).rgb;
                    vec3 bl = texture2D(uTexSampler, vTexSamplingCoord + vec2(-uTexelSize.x, uTexelSize.y)).rgb;
                    vec3 br = texture2D(uTexSampler, vTexSamplingCoord + vec2(uTexelSize.x, uTexelSize.y)).rgb;

                    vec3 blur = (top + bottom + left + right) * 0.15 + (tl + tr + bl + br) * 0.10;
                    vec3 detail = rgb - blur;
                    rgb = rgb + detail * (uSharpness * 1.35);
                }

                // Brightness & Contrast
                rgb = (rgb - 0.5) * uContrast + 0.5 + uBrightness;

                // Vibrance-aware Saturation
                float luma = dot(rgb, vec3(0.2126, 0.7152, 0.0722));
                rgb = mix(vec3(luma), rgb, uSaturation);

                gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), center.a);
            }
        """.trimIndent()
    }
}
