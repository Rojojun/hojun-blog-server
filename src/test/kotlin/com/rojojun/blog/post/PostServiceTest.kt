package com.rojojun.blog.post

import com.rojojun.blog.clap.persistence.ClapRepository
import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.persistence.PostJpaRepository
import com.rojojun.blog.post.presentation.PostDto
import com.rojojun.blog.reply.persistence.ReplyJpaRepository
import com.rojojun.blog.tag.persistence.TagJpaRepository
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PostServiceTest {
    private val repository = mock(PostJpaRepository::class.java)
    private val service = PostService(
        repository,
        mock(TagJpaRepository::class.java),
        mock(ClapRepository::class.java),
        mock(ReplyJpaRepository::class.java),
    )

    @Test
    fun `빈 초안을 발행하면 검증에 실패한다`() {
        val draft = PostModel(readCount = 0, title = "", content = "", contentFormat = "MARKDOWN")
        `when`(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(draft)

        assertFailsWith<IllegalArgumentException> { service.publishPost(1, PostDto.PublishRequest()) }
        assertEquals(PostStatus.DRAFT, draft.status)
    }

    @Test
    fun `발행할 때 같은 초안을 갱신한다`() {
        val draft = testPost()
        `when`(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(draft)

        val published = assertNotNull(service.publishPost(1, PostDto.PublishRequest(slug = "제목")))
        assertEquals(draft.id, published.id)
        assertEquals(PostStatus.PUBLISHED, published.status)
        assertEquals("제목", published.slug)
        assertNotNull(published.publishedAt)
    }

    @Test
    fun `단건 조회가 활성 글만 조회하는 저장소에 위임한다`() {
        val published = testPost().apply { publish(PostStatus.PUBLISHED, "제목", createdAt) }
        `when`(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(published)
        assertNotNull(service.getPost(1))
        assertNull(service.getPost(999))
    }

    @Test
    fun `삭제하면 삭제 시각을 기록하고 공개 상태는 유지한다`() {
        val draft = testPost()
        `when`(repository.findByIdAndDeletedAtIsNull(1)).thenReturn(draft)

        assertTrue(service.delete(1))
        assertNotNull(draft.deletedAt)
        assertEquals(PostStatus.DRAFT, draft.status)
    }

    @Test
    fun `목록 조회가 활성 글 페이지를 반환한다`() {
        val pageable = PageRequest.of(0, 10)
        val page = PageImpl(listOf(testPost()))
        `when`(repository.findAllByStatusAndDeletedAtIsNull(PostStatus.PUBLISHED, pageable)).thenReturn(page)

        assertEquals(page, service.getPosts(pageable))
    }
}
