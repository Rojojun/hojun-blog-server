package com.rojojun.blog.post.domain

import arrow.core.Either
import arrow.core.raise.context.bind
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.rojojun.blog.common.DataEntity
import com.rojojun.blog.post.PostError
import java.time.Instant
import java.util.Collections.emptySet
import javax.swing.text.html.HTML

sealed interface Post: DataEntity {
    val id: Int
    val createdAt: Instant
    val updatedAt: Instant

    data class DraftPost(
        override val id: Int,
        val title: String,
        val content: String,
        val details: PostDetails,
        override val createdAt: Instant,
        override val updatedAt: Instant,
    ) : Post

    data class PublishedPost(
        override val id: Int,
        val slug: Slug,
        val title: PostTitle,
        val content: PostContent,
        val details: PostDetails,
        val visibility: Visibility,
        val publishedAt: Instant,
        override val createdAt: Instant,
        override val updatedAt: Instant,
    ) : Post
}

data class NewDraft(
    val title: String = "",
    val content: String = "",
    val details: PostDetails = PostDetails(),
)

data class PostDetails(
    val subtitle: String? = null,
    val contentFormat: ContentFormat = ContentFormat.MARKDOWN,
    val coverImageUrl: String? = null,
    val tags: Set<String> = emptySet(),
)

enum class ContentFormat {
    MARKDOWN,
}

enum class Visibility {
    PUBLISHED, UNLISTED
}

enum class SlugError {
    INVALID_FORMAT,
    TOO_LONG,
}

fun createDraft(input: NewDraft, id: Int, createdAt: Instant): Post.DraftPost =
    Post.DraftPost(
        id = id,
        title = input.title,
        content = input.content,
        details = input.details,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

fun editDraft(draft: Post.DraftPost, title: String, content: String, details: PostDetails, now: Instant): Post.DraftPost =
    draft.copy(title = title, content = content, details = details, updatedAt = now)

fun publish(draft: Post.DraftPost, slug: Slug, visibility: Visibility, now: Instant): Either<PostError, Post.PublishedPost>
    = either {
        val title = PostTitle(draft.title).bind()
        val content = PostContent(draft.content).bind()

        Post.PublishedPost(
            id = draft.id,
            slug = slug,
            title = title,
            content = content,
            details = draft.details,
            visibility = visibility,
            publishedAt = now,
            createdAt = draft.createdAt,
            updatedAt = now,
        )
    }

fun editPublished(post: Post.PublishedPost, title: String, content: String, details: PostDetails, now: Instant): Either<PostError, Post.PublishedPost> =
    either {
        val validTitle = PostTitle(title).bind()
        val validContent = PostContent(content).bind()

        post.copy(
            title = validTitle,
            content = validContent,
            details = details,
            updatedAt = now,
        )
    }

fun changeVisibility(post: Post.PublishedPost, visibility: Visibility, now: Instant): Post.PublishedPost =
    if (post.visibility == visibility) {
        post
    } else {
        post.copy(visibility = visibility, updatedAt = now)
    }

@JvmInline
value class PostTitle private constructor(val title: String) {
    companion object {
        private const val MAX_LENGTH = 100

        operator fun invoke(title: String): Either<PostError, PostTitle> = either {
            ensure(title.isNotBlank()) { PostError.BlankTitle }
            ensure(title.length <= MAX_LENGTH) { PostError.TitleTooLong(MAX_LENGTH) }
            PostTitle(title)
        }
    }
}

@JvmInline
value class PostContent private constructor(val content: String) {
    companion object {
        private const val MAX_LENGTH = 5_000

        operator fun invoke(content: String): Either<PostError, PostContent> = either {
            ensure(content.isNotBlank()) { PostError.BlankContent }
            ensure(content.length <= MAX_LENGTH) { PostError.ContentTooLong(MAX_LENGTH) }
            PostContent(content)
        }
    }
}

@JvmInline
value class Slug private constructor(val value: String) {
    companion object {
        private const val MAX_LENGTH = 255
        private val format = Regex("""[\p{L}\p{N}]+(?:-[\p{L}\p{N}]+)*""")

        operator fun invoke(value: String): Either<SlugError, Slug> = either {
            ensure(value.length <= MAX_LENGTH) { SlugError.TOO_LONG }
            ensure(format.matches(value)) { SlugError.INVALID_FORMAT }
            Slug(value)
        }
    }
}
