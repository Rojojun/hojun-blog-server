package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.raise.either
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.createDraft
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Component
class PostRepositoryAdapter(
    private val jpaRepository: PostJpaRepository
) : PostRepository {
    override fun insertDraft(
        input: NewDraft,
        now: Instant
    ): Either<PostError, Post.DraftPost> = either {
        jpaRepository.save(input.toDraftRow(now))
            .let { createDraft(
                input = input,
                id = it.id ?: raise(PostError.InvalidStoredPost),
                createdAt = it.createdAt,
            ) }
    }

    override fun findId(id: Int): Either<PostError, Post> =
        findView(id).map { it.post }

    override fun findView(id: Int): Either<PostError, PostView> = either {
        val row = jpaRepository.findByIdOrNull(id) ?: raise(PostError.PostNotFound)
        PostView(row.toPost(tags = emptySet()).bind(), row.readCount)
    }

    override fun findViews(pageable: Pageable): Page<PostView> =
        jpaRepository.findAll(pageable).map { row ->
            val post = row.toPost(tags = emptySet()).getOrElse {
                error("Could not restore stored post ${row.id}")
            }
            PostView(post, row.readCount)
        }

    @Transactional
    override fun update(post: Post): Either<PostError, Unit> = either {
        val current = jpaRepository.findByIdOrNull(post.id) ?: raise(PostError.PostNotFound)
        jpaRepository.save(post.toEntity(current.readCount))
        Unit
    }

    @Transactional
    override fun deleteId(id: Int): Either<PostError, Unit> = either {
        val current = jpaRepository.findByIdOrNull(id) ?: raise(PostError.PostNotFound)
        jpaRepository.delete(current)
    }
}
