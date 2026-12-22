package com.rojojun.blog.post.presentation

import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.net.URI

@RequestMapping("/api/v1/admin/posts")
@RestController
class PostApi(private val postService: PostService) {
    @PostMapping
    fun post(@RequestBody request: PostDto.CreateRequest): ResponseEntity<PostDto.Response> {
        val post = postService.createPost(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/posts/${post.id}"))
            .body(PostDto.Response.from(post))
    }

    @PostMapping("/drafts")
    fun createDraft(@RequestBody request: PostDto.Request): ResponseEntity<PostDto.Response> {
        val post = postService.saveDraft(request)
        return ResponseEntity.created(URI.create("/api/v1/admin/posts/${post.id}"))
            .body(PostDto.Response.from(post, postService.getTagNames(post.id)))
    }

    @PutMapping("/{id}/draft")
    fun updateDraft(
        @PathVariable id: Long,
        @RequestBody request: PostDto.Request,
    ): ResponseEntity<PostDto.Response> =
        postService.updateDraft(id, request)?.let { post ->
            ResponseEntity.ok(PostDto.Response.from(post, postService.getTagNames(id)))
        }
            ?: ResponseEntity.notFound().build()

    @GetMapping("/{id}")
    fun getPost(@PathVariable id: Long): ResponseEntity<PostDto.Response> =
        postService.getAdminPost(id)?.let { post ->
            ResponseEntity.ok(PostDto.Response.from(post, postService.getTagNames(id)))
        }
            ?: ResponseEntity.notFound().build()

    @GetMapping
    fun getPosts(
        pageable: Pageable,
        @RequestParam(required = false) status: PostStatus? = null,
    ): ResponseEntity<Page<PostDto.Response>> =
        ResponseEntity.ok(postService.getAdminPosts(status, pageable).map { PostDto.Response.from(it) })

    @PutMapping("/{id}")
    fun update(
        @PathVariable id: Long,
        @RequestBody request: PostDto.UpdateRequest,
    ): ResponseEntity<PostDto.Response> =
        postService.updatePost(id, request)?.let { ResponseEntity.ok(PostDto.Response.from(it)) }
            ?: ResponseEntity.notFound().build()

    @PostMapping("/{id}/publish")
    fun publish(
        @PathVariable id: Long,
        @RequestBody request: PostDto.PublishRequest,
    ): PostDto.Response =
        postService.publishPost(id, request)?.let { PostDto.Response.from(it) }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> =
        if (postService.delete(id)) ResponseEntity.noContent().build()
        else ResponseEntity.notFound().build()
}
