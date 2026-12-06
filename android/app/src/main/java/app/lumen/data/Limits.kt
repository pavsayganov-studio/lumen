package app.lumen.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Input that comes from outside the app (a backup file, a web page) is never read past these sizes. */
internal const val MAX_BACKUP_BYTES = 8 * 1024 * 1024
internal const val MAX_PAGE_BYTES = 2 * 1024 * 1024

/** The bytes of [stream], or null when it holds more than [limit]. */
internal fun readCapped(stream: InputStream, limit: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val chunk = ByteArray(8192)
    while (true) {
        val read = stream.read(chunk)
        if (read < 0) return out.toByteArray()
        if (out.size() + read > limit) return null
        out.write(chunk, 0, read)
    }
}
