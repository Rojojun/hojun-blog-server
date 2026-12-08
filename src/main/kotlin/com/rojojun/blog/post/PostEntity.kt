package com.rojojun.blog.post

import com.rojojun.blog.common.PersistenceEntity
import com.rojojun.blog.post.domain.ContentFormat
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.PostDetails
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table
import java.time.Instant

enum class PostStatus {
    DRAFT,
    PUBLISHED,
    UNLISTED,
}

@Table("posts")
data class PostEntity(
    @Id val id: Int? = null,
    val status: PostStatus,
    val readCount: Int,
    val title: String,
    val subtitle: String?,
    val content: String,
    val contentFormat: String,
    val coverImageUrl: String?,
    val slug: String?,
    val publishedAt: Instant?,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
): PersistenceEntity
