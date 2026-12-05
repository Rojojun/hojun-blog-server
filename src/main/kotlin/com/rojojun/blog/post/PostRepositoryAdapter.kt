package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.createDraft
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class PostRepositoryAdapter(
    private val jdbcRepository: PostJdbcRepository
) : PostRepository {
    override fun insertDraft(
        input: NewDraft,
        now: Instant
    ): Either<PostError, Post.DraftPost> = either {
        jdbcRepository.save(input.toDraftRow(now))
            .let { createDraft(
                input = input,
                id = it.id ?: raise(PostError.InvalidStoredPost),
                createdAt = it.createdAt,
            ) }
    }

    override fun findId(id: Int): Either<PostError, Post> = either {
        (jdbcRepository.findByIdOrNull(id) ?: raise(PostError.PostNotFound))
            .toPost(tags = emptySet()).bind()
    }

    override fun update(post: Post): Either<PostError, Unit> =
        jdbcRepository.
        either<PostError, Unit> { jdbcRepository.save(post.toEntity()) }

    override fun deleteId(id: Int): Boolean { }
}
