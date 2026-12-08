package com.rojojun.blog.post

import com.rojojun.blog.common.BaseJpaEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import java.time.Instant

enum class PostStatus {
    DRAFT,
    PUBLISHED,
    UNLISTED,
}

@Entity
@Table(name = "posts")
class PostEntity(
    id: Int? = null,
    @field:Enumerated(EnumType.STRING)
    @field:Column(length = 16, nullable = false)
    val status: PostStatus,
    @field:Column(nullable = false, updatable = false)
    val readCount: Int,
    @field:Column(columnDefinition = "text", nullable = false)
    val title: String,
    @field:Column(columnDefinition = "text")
    val subtitle: String?,
    @field:Column(columnDefinition = "text", nullable = false)
    val content: String,
    @field:Column(length = 32, nullable = false)
    val contentFormat: String,
    @field:Column(columnDefinition = "text")
    val coverImageUrl: String?,
    @field:Column(length = 255, unique = true)
    val slug: String?,
    val publishedAt: Instant?,
    createdAt: Instant,
    updatedAt: Instant,
) : BaseJpaEntity(id, createdAt, updatedAt)
