package com.rojojun.blog.post.presentation

import com.rojojun.blog.post.application.PostService
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

@RestController
@RequestMapping("/api/v1/posts", "/posts")
class PublicPostApi(private val postService: PostService) {
    @GetMapping
    fun list(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int,
        @RequestParam(defaultValue = "latest") sort: String,
        @RequestParam(defaultValue = "") q: String,
    ): PublicPostPage {
        if (page < 0 || size !in 1..100) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지는 0 이상, 크기는 1~100이어야 합니다.")
        }

        val order = when (sort) {
            "latest" -> Sort.by(Sort.Direction.DESC, "publishedAt", "id")
            "popular" -> Sort.by(Sort.Direction.DESC, "readCount", "publishedAt", "id")
            else -> throw ResponseStatusException(HttpStatus.BAD_REQUEST, "지원하지 않는 정렬입니다.")
        }
        val posts = postService.getPublicPosts(q, PageRequest.of(page, size, order))

        return PublicPostPage(
            content = posts.content.map { post ->
                PublicPostSummary(
                    id = post.id,
                    slug = checkNotNull(post.slug),
                    title = post.title,
                    subtitle = post.subtitle,
                    coverImageUrl = post.coverImageUrl,
                    publishedAt = checkNotNull(post.publishedAt).toInstant(),
                )
            },
            page = posts.number,
            size = posts.size,
            totalElements = posts.totalElements,
            totalPages = posts.totalPages,
            hasNext = posts.hasNext(),
        )
    }

    @GetMapping("/{slug}")
    fun detail(@PathVariable slug: String): PublicPostDetail {
        val post = postService.getPublicPost(slug)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

        return PublicPostDetail(
            id = post.id,
            slug = checkNotNull(post.slug),
            title = post.title,
            subtitle = post.subtitle,
            content = post.content,
            contentFormat = post.contentFormat,
            coverImageUrl = post.coverImageUrl,
            viewCount = post.readCount,
            publishedAt = checkNotNull(post.publishedAt).toInstant(),
            updatedAt = post.updatedAt.toInstant(),
        )
    }
}

data class PublicPostPage(
    val content: List<PublicPostSummary>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val hasNext: Boolean,
)

data class PublicPostSummary(
    val id: Long,
    val slug: String,
    val title: String,
    val subtitle: String?,
    val coverImageUrl: String?,
    val publishedAt: Instant,
)

data class PublicPostDetail(
    val id: Long,
    val slug: String,
    val title: String,
    val subtitle: String?,
    val content: String,
    val contentFormat: String,
    val coverImageUrl: String?,
    val viewCount: Int,
    val publishedAt: Instant,
    val updatedAt: Instant,
)
