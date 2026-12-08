package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.raise.either
import com.rojojun.blog.post.domain.NewDraft
import com.rojojun.blog.post.domain.PostContent
import com.rojojun.blog.post.domain.PostTitle
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class PostService(
    private val postRepository: PostRepository
) {
    fun getPosts(pageable: Pageable): Page<PostView> = postRepository.findViews(pageable)

    fun createPost(command: PostCommand): Either<PostError, PostView> =
        either {
            val title = PostTitle(command.title).bind()
            val content = PostContent(command.content).bind()
            val draft = postRepository.insertDraft(
                NewDraft(title = title.title, content = content.content),
                Instant.now(),
            ).bind()
            PostView(draft, readCount = 0)
        }

    fun getPost(id: Int): Either<PostError, PostView> = postRepository.findView(id)
}
