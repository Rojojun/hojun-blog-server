package com.rojojun.blog.post.application

import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.persistence.PostJpaRepository
import com.rojojun.blog.post.presentation.PostDto
import jakarta.transaction.Transactional
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.time.ZonedDateTime

@Service
class PostService(
    private val postJpaRepository: PostJpaRepository
) {
    @Transactional
    fun createPost(request: PostDto.CreateRequest): PostModel {
        val post = PostModel(
            readCount = 0,
            title = request.title,
            subtitle = request.subtitle,
            content = request.content,
            contentFormat = "MARKDOWN",
            coverImageUrl = request.coverImageUrl,
        )
        post.publish(PostStatus.PUBLISHED, request.slug, ZonedDateTime.now())
        return postJpaRepository.save(post)
    }

    @Transactional
    fun saveDraft(request: PostDto.Request) =
        postJpaRepository.save(
            PostModel(
                readCount = 0,
                title = request.title,
                subtitle = request.subtitle,
                content = request.content,
                contentFormat = "MARKDOWN",
                coverImageUrl = request.coverImageUrl,
            )
        )

    fun getPost(id: Long): PostModel? =
        findActivePost(id)?.takeUnless { it.status == PostStatus.DRAFT }

    fun getPosts(pageable: Pageable): Page<PostModel> =
        postJpaRepository.findAllByStatusAndDeletedAtIsNull(PostStatus.PUBLISHED, pageable)

    fun getAdminPost(id: Long): PostModel? = findActivePost(id)

    fun getAdminPosts(status: PostStatus?, pageable: Pageable): Page<PostModel> =
        if (status == null) postJpaRepository.findAllByDeletedAtIsNull(pageable)
        else postJpaRepository.findAllByStatusAndDeletedAtIsNull(status, pageable)

    fun getPublicPosts(query: String, pageable: Pageable): Page<PostModel> =
        if (query.isBlank()) getPosts(pageable)
        else postJpaRepository.searchByStatus(PostStatus.PUBLISHED, query.trim(), pageable)

    fun getPublicPost(slug: String): PostModel? =
        postJpaRepository.findBySlugAndStatusInAndDeletedAtIsNull(
            slug,
            listOf(PostStatus.PUBLISHED, PostStatus.UNLISTED),
        )

    @Transactional
    fun updatePost(id: Long, request: PostDto.UpdateRequest): PostModel? {
        val post = getPost(id) ?: return null
        post.update(request.title, request.subtitle, request.content, request.coverImageUrl)
        return post
    }

    @Transactional
    fun publishPost(id: Long, request: PostDto.PublishRequest): PostModel? {
        val post = findActivePost(id) ?: return null
        post.publish(request.visibility, request.slug, ZonedDateTime.now())
        return post
    }

    @Transactional
    fun delete(id: Long): Boolean {
        val post = findActivePost(id) ?: return false
        post.delete()
        return true
    }

    private fun findActivePost(id: Long): PostModel? = postJpaRepository.findByIdAndDeletedAtIsNull(id)
}
