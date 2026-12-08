package com.rojojun.blog.post

import arrow.core.Either
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import java.time.Instant

interface PostRepository {
    fun insertDraft(input: NewDraft, now: Instant): Either<PostError, Post.DraftPost>
    fun findId(id: Int): Either<PostError, Post>
    fun update(post: Post): Either<PostError, Unit>
    fun deleteId(id: Int): Either<PostError, Unit>
}
