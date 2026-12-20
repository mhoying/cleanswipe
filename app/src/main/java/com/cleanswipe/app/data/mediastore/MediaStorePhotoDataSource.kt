package com.cleanswipe.app.data.mediastore

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.cleanswipe.app.domain.model.BucketClassifier
import com.cleanswipe.app.domain.model.PhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface PhotoDataSource {
    suspend fun loadAllPhotos(): List<PhotoItem>
}

class MediaStorePhotoDataSource(
    private val context: Context
) : PhotoDataSource {

    override suspend fun loadAllPhotos(): List<PhotoItem> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<PhotoItem>()
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.RELATIVE_PATH,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )

        val selection = buildString {
            append("${MediaStore.MediaColumns.IS_TRASHED} = 0")
            append(" AND ${MediaStore.MediaColumns.IS_PENDING} = 0")
            append(" AND ${MediaStore.Images.Media.SIZE} > 0")
        }

        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val relPathCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "IMG_$id"
                val rawDateTaken = if (cursor.isNull(dateTakenCol)) 0L else cursor.getLong(dateTakenCol)
                val rawDateAdded = if (cursor.isNull(dateAddedCol)) 0L else cursor.getLong(dateAddedCol)
                val sizeBytes = if (cursor.isNull(sizeCol)) 0L else cursor.getLong(sizeCol)
                val width = if (cursor.isNull(widthCol)) 0 else cursor.getInt(widthCol)
                val height = if (cursor.isNull(heightCol)) 0 else cursor.getInt(heightCol)
                val relativePath = cursor.getString(relPathCol).orEmpty()
                val bucketName = cursor.getString(bucketCol).orEmpty()

                val timestampMs = BucketClassifier.resolveTimestampMs(rawDateTaken, rawDateAdded)
                val yearMonth = BucketClassifier.toYearMonth(timestampMs)
                val isScreenshot = BucketClassifier.isScreenshot(relativePath, bucketName)
                val contentUri = ContentUris.withAppendedId(collection, id).toString()

                photos.add(
                    PhotoItem(
                        id = id,
                        contentUri = contentUri,
                        displayName = name,
                        dateTakenMs = timestampMs,
                        sizeBytes = sizeBytes,
                        width = width,
                        height = height,
                        relativePath = relativePath,
                        bucketDisplayName = bucketName,
                        isScreenshot = isScreenshot,
                        yearMonth = yearMonth
                    )
                )
            }
        }

        // Ensure strict newest-first order by resolved timestamp
        photos.sortByDescending { it.dateTakenMs }
        photos
    }
}
