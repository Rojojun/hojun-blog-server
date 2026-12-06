package com.rojojun.blog.post

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import com.rojojun.blog.common.CommandToModel
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.PostContent
import com.rojojun.blog.post.domain.PostTitle
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service

@Service
class PostService(
    private val postRepository: PostRepository
) {
    val getPosts: (Pageable) -> Page<Post.IssuedPost> = { pageable ->
        postRepository.findPosts(pageable)
    }

    val createPost: (PostCommand) -> Either<PostError, Post.IssuedPost> = { command ->
        postConvert(command).map(savePost)
    }

    val getPost: (Int) -> Either<PostError, Post.IssuedPost> = { id ->
        either {
            ensureNotNull(postRepository.findPost(id)) { PostError.PostNotFound }
        }
    }

    private val postConvert = CommandToModel<PostCommand, PostError, Post.WritingPost> { command ->
        either {
            val title = PostTitle(command.title).bind()
            val content = PostContent(command.content).bind()
            Post.WritingPost(title = title, content = content)
        }
    }

    private val saver: (PostRepository) -> (Post.WritingPost) -> Post.IssuedPost = { repository ->
        { writingPost -> repository.save(writingPost) }
    }

    private val savePost = saver(postRepository)
}
