package com.rojojun.blog.post

import com.rojojun.blog.common.Command
import com.rojojun.blog.common.Response
import com.rojojun.blog.post.domain.Post
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.ResponseEntity
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.time.Instant

@RequestMapping("/posts")
@RestController
class PostApi (
    private val postService: PostService
) {
    @PostMapping
    fun post(@RequestBody postCommand: PostCommand): ResponseEntity<Any> =
        postService.createPost(postCommand).fold(
            ifLeft = { error ->
                if (error == PostError.InvalidStoredPost) {
                    ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
                } else {
                    ResponseEntity.badRequest().body(error)
                }
            },
            ifRight = { created ->
                ResponseEntity.created(URI.create("/posts/${created.post.id}")).body(toResponse(created))
            },
        )

    @GetMapping("/{id}")
    fun getPost(@PathVariable id: Int): ResponseEntity<PostResponse> =
        postService.getPost(id).fold(
            ifLeft = { error ->
                if (error == PostError.PostNotFound) ResponseEntity.notFound().build()
                else ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
            },
            ifRight = { ResponseEntity.ok(toResponse(it)) }
        )

    @GetMapping
    fun getPosts(pageable: Pageable): ResponseEntity<Page<PostResponse>> =
        ResponseEntity.ok(postService.getPosts(pageable).map { toResponse(it) })

    private fun toResponse(view: PostView): PostResponse {
        val post = view.post
        val (title, content) = when (post) {
            is Post.DraftPost -> post.title to post.content
            is Post.PublishedPost -> post.title.title to post.content.content
        }
        return PostResponse(
            id = post.id,
            readCount = view.readCount,
            createdAt = post.createdAt,
            updatedAt = post.updatedAt,
            title = title,
            content = content,
        )
    }
}

data class PostCommand(
    val title: String,
    val content: String,
): Command

data class PostResponse(
    val id: Int,
    val readCount: Int,
    val createdAt: Instant,
    val updatedAt: Instant,
    val title: String,
    val content: String,
): Response
