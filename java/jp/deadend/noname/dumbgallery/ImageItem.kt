package jp.deadend.noname.dumbgallery

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri

data class ImageItem(
    val uri: Uri,
    val name: String,
    val lastModified: Long,
    val mime: String,
    val size: Long
)

fun isVideo(item: ImageItem) = item.mime.startsWith(VIDEO_MIME)

fun getImageResolutionStr(item: ImageItem, context: Context) : String {
    if (isVideo(item)) {
        val metadataRetriever = MediaMetadataRetriever()
        metadataRetriever.setDataSource(context, item.uri)
        val width = metadataRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        val height = metadataRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)

        return "$width x $height"
    } else {
        val decodeOptions = BitmapFactory.Options()
        decodeOptions.inJustDecodeBounds = true
        val stream = context.contentResolver.openInputStream(item.uri) ?: return "size unavailable"
        BitmapFactory.decodeStream(stream.buffered(), null, decodeOptions)
        stream.close()

        return "${decodeOptions.outWidth} x ${decodeOptions.outHeight}"
    }
}

fun bytesToStr(bytes: Long) = when {
    bytes == Long.MIN_VALUE || bytes < 0 -> "N/A"
    bytes < 1024L -> "$bytes B"
    bytes <= 0xfffccccccccccccL shr 40 -> "%.1f KiB".format(bytes.toDouble() / (0x1 shl 10))
    bytes <= 0xfffccccccccccccL shr 30 -> "%.1f MiB".format(bytes.toDouble() / (0x1 shl 20))
    bytes <= 0xfffccccccccccccL shr 20 -> "%.1f GiB".format(bytes.toDouble() / (0x1 shl 30))
    bytes <= 0xfffccccccccccccL shr 10 -> "%.1f TiB".format(bytes.toDouble() / (0x1 shl 40))
    bytes <= 0xfffccccccccccccL -> "%.1f PiB".format((bytes shr 10).toDouble() / (0x1 shl 40))
    else -> "%.1f EiB".format((bytes shr 20).toDouble() / (0x1 shl 40))
}
