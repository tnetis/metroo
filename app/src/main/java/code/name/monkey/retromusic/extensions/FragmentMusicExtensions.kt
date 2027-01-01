package code.name.monkey.retromusic.extensions

import android.util.LruCache
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import code.name.monkey.retromusic.model.Song
import code.name.monkey.retromusic.util.RetroUtil
import org.jaudiotagger.audio.AudioFileIO
import java.io.File
import java.net.URLEncoder

private val songInfoCache = LruCache<String, String>(32)

fun getSongInfo(song: Song): String {
    val key = "${song.id}:${song.dateModified}"
    songInfoCache.get(key)?.let { return it }
    val file = File(song.data)
    val result = if (file.exists()) {
        try {
            val audioHeader = AudioFileIO.read(file).audioHeader
            val string: StringBuilder = StringBuilder()
            val uriFile = file.toUri()
            string.append(getMimeType(uriFile.toString())).append(" • ")
            string.append(audioHeader.bitRate).append(" kb/s").append(" • ")
            string.append(RetroUtil.frequencyCount(audioHeader.sampleRate.toInt()))
                .append(" kHz")
            string.toString()
        } catch (er: Exception) {
            " - "
        }
    } else {
        "-"
    }
    songInfoCache.put(key, result)
    return result
}

private fun getMimeType(url: String): String {
    var type: String? = MimeTypeMap.getFileExtensionFromUrl(
        URLEncoder.encode(url, "utf-8")
    ).uppercase()
    if (type == null) {
        type = url.substring(url.lastIndexOf(".") + 1)
    }
    return type
}