package com.rojojun.blog.post

import com.rojojun.blog.clap.persistence.ClapRepository
import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.persistence.PostJpaRepository
import com.rojojun.blog.post.presentation.PostDto
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@Testcontainers
@DataJpaTest
@Import(PostService::class, ClapRepository::class)
class PostRepositoryAdapterTest {
    @Autowired
    private lateinit var service: PostService

    @Autowired
    private lateinit var repository: PostJpaRepository

    @Test
    fun `빈 초안을 저장하면 id가 발급되고 기본 상태는 DRAFT다`() {
        val draft = service.saveDraft(PostDto.Request())
        repository.flush()

        assertTrue(draft.id > 0)
        assertEquals(PostStatus.DRAFT, assertNotNull(repository.findByIdOrNull(draft.id)).status)
        assertNull(draft.publishedAt)
    }

    @Test
    fun `발행해도 초안의 id와 커버는 유지된다`() {
        val draft = service.saveDraft(PostDto.Request(title = "내 첫 글", content = "본문", coverImageUrl = "/cover.png"))
        val published = assertNotNull(service.publishPost(draft.id, PostDto.PublishRequest()))
        repository.flush()

        assertEquals(draft.id, published.id)
        assertEquals("내-첫-글", published.slug)
        assertEquals("/cover.png", published.coverImageUrl)
        assertEquals(PostStatus.PUBLISHED, published.status)
    }

    @Test
    fun `소프트 삭제한 글은 단건과 목록에서 제외된다`() {
        val post = service.createPost(PostDto.CreateRequest(title = "삭제할 글", content = "본문"))
        assertTrue(service.delete(post.id))
        repository.flush()

        assertNotNull(assertNotNull(repository.findByIdOrNull(post.id)).deletedAt)
        assertNull(service.getPost(post.id))
        assertTrue(service.getPosts(PageRequest.of(0, 10)).none { it.id == post.id })
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:17")
    }
}
