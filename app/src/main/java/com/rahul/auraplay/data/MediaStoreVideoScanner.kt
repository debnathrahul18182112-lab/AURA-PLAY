package com.rahul.auraplay.data

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaStoreVideoScanner {

    suspend fun scanVideos(context: Context): List<VideoItem> = withContext(Dispatchers.IO) {
        val videos = mutableListOf<VideoItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE
        )

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Video.Media.TITLE)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durationCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndex(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val mimeCol = cursor.getColumnIndex(MediaStore.Video.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val rawDisplayName = if (displayNameCol >= 0) cursor.getString(displayNameCol) else null
                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol) else null
                    val cleanDisplayName = rawDisplayName?.takeIf { it.isNotBlank() }
                        ?: rawTitle?.takeIf { it.isNotBlank() }
                        ?: "Video_$id"
                    val cleanTitle = rawTitle?.takeIf { it.isNotBlank() }
                        ?: cleanDisplayName.substringBeforeLast('.')

                    val bucketId = if (bucketIdCol >= 0) cursor.getString(bucketIdCol) ?: "root" else "root"
                    val bucketName = if (bucketNameCol >= 0) {
                        cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Internal Storage"
                    } else {
                        "Internal Storage"
                    }

                    val duration = if (durationCol >= 0) cursor.getLong(durationCol).coerceAtLeast(0L) else 0L
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) else 0L
                    val width = if (widthCol >= 0) cursor.getInt(widthCol) else 0
                    val height = if (heightCol >= 0) cursor.getInt(heightCol) else 0
                    val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "video/*" else "video/*"

                    videos.add(
                        VideoItem(
                            id = id,
                            uri = contentUri,
                            title = cleanTitle,
                            displayName = cleanDisplayName,
                            folderId = bucketId,
                            folderName = bucketName,
                            durationMs = duration,
                            sizeBytes = size,
                            dateAddedSec = dateAdded,
                            width = width,
                            height = height,
                            mimeType = mime
                        )
                    )
                }
            }
        }
        videos
    }

    fun groupByFolders(videos: List<VideoItem>): List<VideoFolder> {
        return videos.groupBy { it.folderId }
            .map { (folderId, items) ->
                val sorted = items.sortedByDescending { it.dateAddedSec }
                VideoFolder(
                    id = folderId,
                    name = sorted.firstOrNull()?.folderName ?: "Videos",
                    videoCount = sorted.size,
                    totalSizeBytes = sorted.sumOf { it.sizeBytes },
                    latestThumbnailUri = sorted.firstOrNull()?.uri,
                    videos = sorted
                )
            }
            .sortedBy { it.name.lowercase() }
    }
}

object UriMetadataHelper {

    fun takeReadPermissionSafely(context: Context, uri: Uri, intentFlags: Int = 0) {
        if (uri.scheme != "content") return
        val takeFlags = (intentFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .let { if (it == 0) Intent.FLAG_GRANT_READ_URI_PERMISSION else it }
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
            }
        }
        val segment = uri.lastPathSegment?.substringAfterLast('/')
        return segment?.takeIf { it.isNotBlank() } ?: "AuraPlay Video"
    }
}
