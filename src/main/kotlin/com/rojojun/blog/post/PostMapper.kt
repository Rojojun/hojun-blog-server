package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.rojojun.blog.post.domain.*
import java.time.Instant

internal fun NewDraft.toDraftRow(now: Instant): PostEntity =
    PostEntity(
        status = PostStatus.DRAFT,
        readCount = 0,
        title = this.title,
        subtitle = this.details.subtitle,
        content = this.content,
        contentFormat = this.details.contentFormat.name,
        coverImageUrl = this.details.coverImageUrl,
        slug = null,
        publishedAt = null,
        createdAt = now,
        updatedAt = now,
    )

internal fun Post.toEntity(readCount: Int): PostEntity =
    when (this) {
        is Post.DraftPost -> PostEntity(
            id = id,
            status = PostStatus.DRAFT,
            title = title,
            subtitle = details.subtitle,
            content = content,
            readCount = readCount,
            contentFormat = details.contentFormat.name,
            coverImageUrl = details.coverImageUrl,
            slug = null,
            publishedAt = null,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

        is Post.PublishedPost -> PostEntity(
            id = id,
            status = when (visibility) {
                Visibility.PUBLISHED -> PostStatus.PUBLISHED
                Visibility.UNLISTED -> PostStatus.UNLISTED
            },
            readCount = readCount,
            title = title.title,
            subtitle = details.subtitle,
            content = content.content,
            contentFormat = details.contentFormat.name,
            coverImageUrl = details.coverImageUrl,
            slug = slug.value,
            publishedAt = publishedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

internal fun PostEntity.toPost(tags: Set<String>): Either<PostError, Post> =
    either {
        val postId = id ?: raise(PostError.InvalidStoredPost)
        val details = PostDetails(
            subtitle = subtitle,
            contentFormat = ContentFormat.entries.firstOrNull { it.name == contentFormat }
                ?: raise(PostError.InvalidStoredPost),
            coverImageUrl = coverImageUrl,
            tags = tags.toSet(),
        )

        when (status) {
            PostStatus.DRAFT -> {
                ensure(slug == null && publishedAt == null) { PostError.InvalidStoredPost }
                Post.DraftPost(
                    id = postId,
                    title = title,
                    content = content,
                    details = details,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                )
            }
            
            PostStatus.PUBLISHED, PostStatus.UNLISTED -> Post.PublishedPost(
                id = postId,
                slug = Slug(slug ?: raise(PostError.InvalidStoredPost))
                    .mapLeft { PostError.InvalidStoredPost }
                    .bind(),
                title = PostTitle(title)
                    .mapLeft { PostError.InvalidStoredPost }
                    .bind(),
                content = PostContent(content)
                    .mapLeft { PostError.InvalidStoredPost }
                    .bind(),
                details = details,
                visibility = if(status == PostStatus.PUBLISHED) {
                    Visibility.PUBLISHED
                } else {
                    Visibility.UNLISTED
                },
                publishedAt = publishedAt ?: raise(PostError.InvalidStoredPost),
                createdAt = createdAt,
                updatedAt = updatedAt,
            )
        }
    }
