package com.rojojun.blog.media.presentation

import com.rojojun.blog.media.application.MediaService
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.FileSystemResource
import org.springframework.core.io.Resource
import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.net.URI
import java.time.Duration

@RestController
class MediaApi(
    private val mediaService: MediaService,
    @param:Value("\${blog.media.public-base-url}") private val publicBaseUrl: String,
) {
    @PostMapping("/api/v1/admin/uploads/images", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun upload(@RequestParam("file") file: MultipartFile): ResponseEntity<MediaDto.UploadResponse> {
        val image = file.inputStream.use(mediaService::storeImage)
        val url = "${publicBaseUrl.trimEnd('/')}/${image.key}"
        return ResponseEntity.created(URI.create(url))
            .body(MediaDto.UploadResponse(url, image.width, image.height))
    }

    @GetMapping("/api/v1/media/{key}")
    fun image(@PathVariable key: String): ResponseEntity<Resource> {
        val image = mediaService.findImage(key) ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        return ResponseEntity.ok()
            .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
            .contentType(MediaType.parseMediaType(image.contentType))
            .header("X-Content-Type-Options", "nosniff")
            .body(FileSystemResource(image.path))
    }
}
