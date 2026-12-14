package com.rojojun.blog.post.domain

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure

enum class SlugError {
    INVALID_FORMAT,
    TOO_LONG,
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
