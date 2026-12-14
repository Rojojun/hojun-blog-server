package com.rojojun.blog.media.application

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.util.UUID
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

@Service
class MediaService(@Value("\${blog.media.directory}") directory: String) {
    private val root = Path.of(directory).toAbsolutePath().normalize()

    fun storeImage(input: InputStream): StoredImage {
        val bytes = input.readNBytes(MAX_BYTES + 1)
        if (bytes.size > MAX_BYTES) throw ImageTooLarge()
        val image = inspect(bytes)
        val key = "${UUID.randomUUID()}.${image.format.extension}"

        Files.createDirectories(root)
        val temporary = Files.createTempFile(root, ".upload-", ".tmp")
        try {
            Files.write(temporary, bytes)
            Files.move(temporary, root.resolve(key))
        } finally {
            Files.deleteIfExists(temporary)
        }
        return StoredImage(key, image.width, image.height)
    }

    fun findImage(key: String): ImageFile? {
        if (!IMAGE_KEY.matches(key)) return null
        val format = ImageFormat.entries.firstOrNull { it.extension == key.substringAfterLast('.') }
            ?: return null
        val path = root.resolve(key)
        if (!Files.isRegularFile(path, NOFOLLOW_LINKS)) return null
        return ImageFile(path, format.contentType)
    }

    private fun inspect(bytes: ByteArray): ImageInfo {
        if (bytes.isEmpty()) throw InvalidImage("이미지 파일이 비어 있습니다.")

        try {
            MemoryCacheImageInputStream(bytes.inputStream()).use { stream ->
                val readers = ImageIO.getImageReaders(stream)
                if (!readers.hasNext()) throw InvalidImage("JPEG, PNG, GIF 이미지만 업로드할 수 있습니다.")
                val reader = readers.next()
                try {
                    val format = ImageFormat.entries.firstOrNull { it.name.equals(reader.formatName, ignoreCase = true) }
                        ?: throw InvalidImage("JPEG, PNG, GIF 이미지만 업로드할 수 있습니다.")
                    reader.setInput(stream, true, true)
                    val width = reader.getWidth(0)
                    val height = reader.getHeight(0)
                    if (width !in 1..MAX_SIDE || height !in 1..MAX_SIDE || width.toLong() * height > MAX_PIXELS) {
                        throw InvalidImage("이미지 크기가 너무 큽니다.")
                    }
                    reader.read(0).flush()
                    return ImageInfo(format, width, height)
                } finally {
                    reader.dispose()
                }
            }
        } catch (failure: IOException) {
            throw InvalidImage("이미지 파일을 읽을 수 없습니다.", failure)
        }
    }

    private data class ImageInfo(val format: ImageFormat, val width: Int, val height: Int)

    private enum class ImageFormat(val extension: String, val contentType: String) {
        JPEG("jpg", "image/jpeg"),
        PNG("png", "image/png"),
        GIF("gif", "image/gif"),
    }

    private companion object {
        const val MAX_BYTES = 10 * 1024 * 1024
        const val MAX_SIDE = 8192
        const val MAX_PIXELS = 16_000_000L
        val IMAGE_KEY = Regex("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(?:jpg|png|gif)")
    }
}

data class StoredImage(val key: String, val width: Int, val height: Int)
data class ImageFile(val path: Path, val contentType: String)

class InvalidImage(message: String, cause: Throwable? = null) : RuntimeException(message, cause)
class ImageTooLarge : RuntimeException("이미지 파일은 10MB 이하여야 합니다.")
