package com.rojojun.blog.post.application

import com.rojojun.blog.clap.persistence.ClapRepository
import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.persistence.PostJpaRepository
import com.rojojun.blog.post.presentation.PostDto
import com.rojojun.blog.reply.persistence.ReplyJpaRepository
import com.rojojun.blog.tag.domain.TagModel
import com.rojojun.blog.tag.domain.TagName
import com.rojojun.blog.tag.persistence.TagJpaRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZoneId
import java.time.ZonedDateTime

@Service
class PostService(
    private val postJpaRepository: PostJpaRepository,
    private val tagRepository: TagJpaRepository,
    private val clapRepository: ClapRepository,
    private val replyRepository: ReplyJpaRepository,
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
        if (request.tags.isNotEmpty()) post.replaceTags(resolveTags(request.tags))
        return postJpaRepository.save(post)
    }

    @Transactional
    fun saveDraft(request: PostDto.Request): PostModel {
        val post = PostModel(
            readCount = 0,
            title = request.title,
            subtitle = request.subtitle,
            content = request.content,
            contentFormat = "MARKDOWN",
            coverImageUrl = request.coverImageUrl,
        )
        request.tags?.let { post.replaceTags(resolveTags(it)) }
        return postJpaRepository.save(post)
    }

    @Transactional
    fun updateDraft(id: Long, request: PostDto.Request): PostModel? {
        val post = findActivePost(id) ?: return null
        val lastUpdatedAt = post.updatedAt.toInstant()
        // 이미 발행된 글이면 충돌보다 그 사실을 먼저 알린다. 예외가 나면 변경은 함께 취소된다.
        post.updateDraft(request.title, request.subtitle, request.content, request.coverImageUrl)
        if (request.expectedUpdatedAt != null && request.expectedUpdatedAt != lastUpdatedAt) throw DraftConflictException()
        request.tags?.let { post.replaceTags(resolveTags(it)) }
        return post
    }

    fun getPost(id: Long): PostModel? =
        findActivePost(id)?.takeUnless { it.status == PostStatus.DRAFT }

    fun getPosts(pageable: Pageable): Page<PostModel> =
        postJpaRepository.findAllByStatusAndDeletedAtIsNull(PostStatus.PUBLISHED, pageable)

    fun getAdminPost(id: Long): PostModel? = findActivePost(id)

    fun getTagNames(id: Long): List<String> = namesByPostIds(listOf(id))[id].orEmpty()

    fun getAdminPosts(status: PostStatus?, pageable: Pageable): Page<PostModel> =
        if (status == null) postJpaRepository.findAllByDeletedAtIsNull(pageable)
        else postJpaRepository.findAllByStatusAndDeletedAtIsNull(status, pageable)

    fun publishedYears(): List<Int> = postJpaRepository.publishedYears()

    @Transactional(readOnly = true)
    fun getPublicPosts(query: String, tag: String, pageable: Pageable, year: Int? = null): Page<PublicPostView> {
        val start = year?.let { ZonedDateTime.of(it, 1, 1, 0, 0, 0, 0, ZoneId.of("Asia/Seoul")) }
        val posts = if (query.isBlank() && tag.isBlank() && year == null) {
            getPosts(pageable)
        } else {
            postJpaRepository.searchByStatus(
                status = PostStatus.PUBLISHED,
                query = query.trim(),
                tag = TagName.normalize(tag),
                filterYear = year != null,
                fromDate = start,
                untilDate = start?.plusYears(1),
                pageable = pageable,
            )
        }
        val ids = posts.content.map { it.id }
        val tags = namesByPostIds(ids)
        val claps = clapRepository.totalsByPostIds(ids)
        val responses = responseCountsByPostIds(ids)
        return posts.map { PublicPostView(it, tags[it.id].orEmpty(), claps[it.id] ?: 0L, responses[it.id] ?: 0L) }
    }

    @Transactional
    fun getPublicPost(slug: String): PublicPostView? {
        val post = postJpaRepository.incrementReadCountAndGet(slug) ?: return null
        val ids = listOf(post.id)
        return PublicPostView(
            post = post,
            tagNames = namesByPostIds(ids)[post.id].orEmpty(),
            clapCount = clapRepository.totalsByPostIds(ids)[post.id] ?: 0L,
            responseCount = responseCountsByPostIds(ids)[post.id] ?: 0L,
        )
    }

    @Transactional
    fun updatePost(id: Long, request: PostDto.UpdateRequest): PostModel? {
        val post = getPost(id) ?: return null
        post.update(request.title, request.subtitle, request.content, request.coverImageUrl)
        request.tags?.let { post.replaceTags(resolveTags(it)) }
        return post
    }

    @Transactional
    fun publishPost(id: Long, request: PostDto.PublishRequest): PostModel? {
        val post = findActivePost(id) ?: return null
        post.publish(request.visibility, request.slug, ZonedDateTime.now())
        request.tags?.let { post.replaceTags(resolveTags(it)) }
        return post
    }

    @Transactional
    fun delete(id: Long): Boolean {
        val post = findActivePost(id) ?: return false
        post.delete()
        return true
    }

    private fun findActivePost(id: Long): PostModel? = postJpaRepository.findByIdAndDeletedAtIsNull(id)

    private fun namesByPostIds(postIds: Collection<Long>): Map<Long, List<String>> =
        if (postIds.isEmpty()) emptyMap()
        else tagRepository.findNamesByPostIds(postIds).groupBy({ it.postId }, { it.name })

    private fun responseCountsByPostIds(postIds: Collection<Long>): Map<Long, Long> =
        if (postIds.isEmpty()) emptyMap()
        else replyRepository.countActiveByPostIds(postIds).associate { it.postId to it.responseCount }

    private fun resolveTags(names: List<String>): Set<TagModel> =
        names.map(TagName::from)
            .distinctBy { it.value.lowercase() }
            .map { name ->
                val tag = tagRepository.findBySlug(name.slug) ?: run {
                    tagRepository.insertIfAbsent(name.value, name.slug)
                    checkNotNull(tagRepository.findBySlug(name.slug))
                }
                require(name.matches(tag.name)) { "다른 이름의 태그가 같은 slug를 사용하고 있습니다." }
                tag
            }
            .toSet()
}

class DraftConflictException : RuntimeException("다른 탭이나 기기에서 먼저 수정된 초안입니다.")

data class PublicPostView(
    val post: PostModel,
    val tagNames: List<String>,
    val clapCount: Long,
    val responseCount: Long,
)
