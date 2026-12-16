package com.rojojun.blog.post.domain

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.rojojun.blog.post.PostError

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
