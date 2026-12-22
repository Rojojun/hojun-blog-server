package com.rojojun.blog.post.presentation

import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import java.time.Instant

class PostDto {
    data class CreateRequest(
        val title: String,
        val subtitle: String? = null,
        val content: String,
        val coverImageUrl: String? = null,
        val slug: String? = null,
        val tags: List<String> = emptyList(),
    )

    data class UpdateRequest(
        val title: String,
        val subtitle: String? = null,
        val content: String,
        val coverImageUrl: String? = null,
        val tags: List<String>? = null,
    )

    data class Request(
        val title: String = "",
        val subtitle: String? = null,
        val content: String = "",
        val coverImageUrl: String? = null,
        val tags: List<String>? = null,
    )

    data class PublishRequest(
        val visibility: PostStatus = PostStatus.PUBLISHED,
        val slug: String? = null,
        val tags: List<String>? = null,
    )

    data class Response(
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
        val tags: List<String>? = null,
    ) {
        companion object {
            fun from(post: PostModel, tags: List<String>? = null): Response = Response(
                tags = tags,
                id = post.id,
                readCount = post.readCount,
                createdAt = post.createdAt.toInstant(),
                updatedAt = post.updatedAt.toInstant(),
                title = post.title,
                subtitle = post.subtitle,
                content = post.content,
                status = post.status,
                slug = post.slug,
                coverImageUrl = post.coverImageUrl,
                publishedAt = post.publishedAt?.toInstant(),
            )
        }
    }
}
