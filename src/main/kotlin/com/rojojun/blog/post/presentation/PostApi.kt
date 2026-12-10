package com.rojojun.blog.post.presentation

import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.net.URI
import java.time.Instant

@RequestMapping("/api/v1/admin/posts")
@RestController
class PostApi(private val postService: PostService) {
    @PostMapping
    fun post(@RequestBody request: PostDto.CreateRequest): ResponseEntity<PostResponse> {
        val post = postService.createPost(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/posts/${post.id}")).body(post.toResponse())
    }

    @GetMapping("/{id}")
    fun getPost(@PathVariable id: Long): ResponseEntity<PostResponse> =
        postService.getAdminPost(id)?.let { ResponseEntity.ok(it.toResponse()) }
            ?: ResponseEntity.notFound().build()

    @GetMapping
    fun getPosts(
        pageable: Pageable,
        @RequestParam(required = false) status: PostStatus? = null,
    ): ResponseEntity<Page<PostResponse>> =
        ResponseEntity.ok(postService.getAdminPosts(status, pageable).map { it.toResponse() })

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @RequestBody request: PostDto.UpdateRequest,
    ): ResponseEntity<PostResponse> =
        postService.updatePost(id, request)?.let { ResponseEntity.ok(it.toResponse()) }
            ?: ResponseEntity.notFound().build()

    @PostMapping("/{id}/publish")
    fun publish(
        @PathVariable id: Long,
        @RequestBody request: PostDto.PublishRequest,
    ): PostResponse = postService.publishPost(id, request)?.toResponse()
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> =
        if (postService.delete(id)) ResponseEntity.noContent().build()
        else ResponseEntity.notFound().build()

    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidPost(failure: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, failure.message ?: "글 입력값이 유효하지 않습니다.")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun conflictingPost(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "글을 저장할 수 없습니다. slug를 확인해 주세요.")

    private fun PostModel.toResponse(): PostResponse =
        PostResponse(
            id = id,
            readCount = readCount,
            createdAt = createdAt.toInstant(),
            updatedAt = updatedAt.toInstant(),
            title = title,
            subtitle = subtitle,
            content = content,
            status = status,
            slug = slug,
            coverImageUrl = coverImageUrl,
            publishedAt = publishedAt?.toInstant(),
        )
}

data class PostResponse(
    val id: Long,
    val readCount: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val title: String,
    val subtitle: String?,
    val content: String,
    val status: PostStatus,
    val slug: String?,
    val coverImageUrl: String?,
    val publishedAt: Instant?,
)
