package com.rojojun.blog.post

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
import arrow.core.getOrElse
import arrow.core.left
import com.rojojun.blog.post.domain.NewDraft
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@Testcontainers
@DataJpaTest
@Import(PostRepositoryAdapter::class)
class PostRepositoryAdapterTest {

    @Autowired
    private lateinit var adapter: PostRepositoryAdapter

    @Autowired
    private lateinit var jpaRepository: PostJpaRepository

    @Test
    fun `초안을 저장하면 id가 발급되고 PostgreSQL에 컬럼이 그대로 저장된다`() {
        val input = NewDraft(title = "제목", content = "내용")
        val draft = adapter.insertDraft(input, Instant.EPOCH).getOrElse { error("초안 저장 실패: $it") }
        jpaRepository.flush()
        val saved = jpaRepository.findByIdOrNull(draft.id)
        assertNotNull(saved)
        assertEquals(input.title, saved.title)
        assertEquals(input.content, saved.content)
    }

    @Test
    fun `저장된 글을 findId로 조회하면 DraftPost로 매핑된다`() {
        val draft = adapter.insertDraft(NewDraft(), Instant.EPOCH).getOrElse { error("초안 저장 실패: $it") }
        val found = adapter.findId(draft.id).getOrElse { error("초안 조회 실패: $it") }
        assertEquals(draft, found)
    }

    @Test
    fun `존재하지 않는 id로 findId를 조회하면 PostNotFound를 반환한다`() {
        assertEquals(PostError.PostNotFound.left(), adapter.findId(-1))
    }

    @Test
    fun `findViews로 조회하면 페이지 정보와 함께 저장된 글 목록을 반환한다`() {
        repeat(3) { i ->
            adapter.insertDraft(NewDraft(title = "제목$i", content = "내용$i"), Instant.EPOCH)
                .getOrElse { error("초안 저장 실패: $it") }
        }

        val page = adapter.findViews(PageRequest.of(0, 2))

        assertEquals(2, page.content.size)
        assertEquals(3, page.totalElements)
        assertEquals(2, page.totalPages)
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:17")
    }
}
