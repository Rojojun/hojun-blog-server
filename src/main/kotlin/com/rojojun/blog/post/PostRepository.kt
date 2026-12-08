package com.rojojun.blog.post

import arrow.core.Either
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

interface PostRepository {
    fun insertDraft(input: NewDraft, now: Instant): Either<PostError, Post.DraftPost>
    fun findId(id: Int): Either<PostError, Post>
    fun findView(id: Int): Either<PostError, PostView>
    fun findViews(pageable: Pageable): Page<PostView>
    fun update(post: Post): Either<PostError, Unit>
    fun deleteId(id: Int): Either<PostError, Unit>
}

data class PostView(val post: Post, val readCount: Int)
