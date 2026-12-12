package com.rojojun.blog.post.presentation

import com.rojojun.blog.post.domain.PostStatus

class PostDto {
    data class CreateRequest(
        val title: String,
        val subtitle: String? = null,
        val content: String,
        val coverImageUrl: String? = null,
        val slug: String? = null,
    )

    data class UpdateRequest(
        val title: String,
        val subtitle: String? = null,
        val content: String,
        val coverImageUrl: String? = null,
    )

    data class Request(
        val title: String = "",
        val subtitle: String? = null,
        val content: String = "",
        val coverImageUrl: String? = null,
    )

    data class PublishRequest(
        val visibility: PostStatus = PostStatus.PUBLISHED,
        val slug: String? = null,
    )
}
