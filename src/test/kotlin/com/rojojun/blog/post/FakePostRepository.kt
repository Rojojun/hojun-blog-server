package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.left
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.createDraft
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

fun testDraft(id: Int = 1): Post.DraftPost =
    createDraft(NewDraft(title = "제목", content = "내용"), id, Instant.EPOCH)

class FakePostRepository(
    private val onInsert: (NewDraft) -> Either<PostError, Post.DraftPost> = { error("insertDraft가 호출되면 안 된다") },
    private val onFindPost: (Int) -> PostView? = { error("findView가 호출되면 안 된다") },
    private val onFindPosts: (Pageable) -> Page<PostView> = { error("findViews가 호출되면 안 된다") },
) : PostRepository {
    override fun insertDraft(input: NewDraft, now: Instant): Either<PostError, Post.DraftPost> = onInsert(input)
    override fun findId(id: Int): Either<PostError, Post> = findView(id).map { it.post }
    override fun findView(id: Int): Either<PostError, PostView> =
        onFindPost(id)?.let { Either.Right(it) } ?: PostError.PostNotFound.left()
    override fun findViews(pageable: Pageable): Page<PostView> = onFindPosts(pageable)
    override fun update(post: Post): Either<PostError, Unit> = error("update가 호출되면 안 된다")
    override fun deleteId(id: Int): Either<PostError, Unit> = error("deleteId가 호출되면 안 된다")
}
