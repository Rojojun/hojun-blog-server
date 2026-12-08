package com.rojojun.blog.post

import com.rojojun.blog.common.ModelToResponse
import com.rojojun.blog.common.Command
import com.rojojun.blog.common.Response
import com.rojojun.blog.post.domain.Post
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.ResponseEntity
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
            ifLeft = { error -> ResponseEntity.badRequest().body(error) },
            ifRight = { issuedPost ->
                ResponseEntity.created(URI.create("/posts/${issuedPost.id}")).body(toResponse(issuedPost))
            },
        )

    @GetMapping("/{id}")
    fun getPost(@PathVariable id: Int): ResponseEntity<PostResponse> =
        postService.getPost(id).fold(
            ifLeft = { ResponseEntity.notFound().build() },
            ifRight = { ResponseEntity.ok(toResponse(it)) }
        )

    @GetMapping
    fun getPosts(pageable: Pageable): ResponseEntity<Page<PostResponse>> =
        ResponseEntity.ok(postService.getPosts(pageable).map { toResponse(it) })

    private val toResponse = ModelToResponse<Post.IssuedPost, PostResponse> { issuedPost ->
        PostResponse(
            id = issuedPost.id,
            readCount = issuedPost.readCount,
            createdAt = issuedPost.createdAt,
            updatedAt = issuedPost.updatedAt,
            title = issuedPost.writingPost.title.title,
            content = issuedPost.writingPost.content.content,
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