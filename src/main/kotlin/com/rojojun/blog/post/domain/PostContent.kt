package com.rojojun.blog.post.domain

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.rojojun.blog.post.PostError

@JvmInline
value class PostContent private constructor(val content: String) {
    companion object {
        private const val MAX_LENGTH = 10_000

        operator fun invoke(content: String): Either<PostError, PostContent> = either {
            ensure(content.isNotBlank()) { PostError.BlankContent }
            ensure(content.length <= MAX_LENGTH) { PostError.ContentTooLong(MAX_LENGTH) }
            PostContent(content)
        }
    }
}
