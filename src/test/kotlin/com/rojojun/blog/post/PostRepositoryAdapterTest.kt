package com.rojojun.blog.post

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageRequest
import org.springframework.data.repository.findByIdOrNull
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import org.testcontainers.utility.DockerImageName
import arrow.core.getOrElse
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.PostContent
import com.rojojun.blog.post.domain.PostTitle
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@Testcontainers
@DataJdbcTest
@Import(PostRepositoryAdapter::class)
class PostRepositoryAdapterTest {

    @Autowired
    private lateinit var adapter: PostRepositoryAdapter

    @Autowired
    private lateinit var jdbcRepository: PostJdbcRepository

    @Test
    fun `WritingPost를 저장하면 id가 발급되고 MySQL에 컬럼이 그대로 저장된다`() {
        val title = PostTitle("제목").getOrElse { error("검증을 통과해야 한다: $it") }
        val content = PostContent("내용").getOrElse { error("검증을 통과해야 한다: $it") }
        val writingPost = Post.WritingPost(title = title, content = content)

        val issuedPost = adapter.save(writingPost)

        val saved = jdbcRepository.findByIdOrNull(issuedPost.id)
        assertNotNull(saved)
        assertEquals(writingPost.title.title, saved.title)
        assertEquals(writingPost.content.content, saved.content)
    }

    @Test
    fun `저장된 글을 findPost로 조회하면 IssuedPost로 매핑된다`() {
        val title = PostTitle("제목").getOrElse { error("검증을 통과해야 한다: $it") }
        val content = PostContent("내용").getOrElse { error("검증을 통과해야 한다: $it") }
        val issuedPost = adapter.save(Post.WritingPost(title = title, content = content))

        val found = adapter.findPost(issuedPost.id)

        assertNotNull(found)
        assertEquals(issuedPost.id, found.id)
        assertEquals(issuedPost.readCount, found.readCount)
    }

    @Test
    fun `존재하지 않는 id로 findPost를 조회하면 null을 반환한다`() {
        val found = adapter.findPost(-1)

        assertEquals(null, found)
    }

    @Test
    fun `findPosts로 조회하면 페이지 정보와 함께 저장된 글 목록을 반환한다`() {
        repeat(3) { i ->
            val title = PostTitle("제목$i").getOrElse { error("검증을 통과해야 한다: $it") }
            val content = PostContent("내용$i").getOrElse { error("검증을 통과해야 한다: $it") }
            adapter.save(Post.WritingPost(title = title, content = content))
        }

        val page = adapter.findPosts(PageRequest.of(0, 2))

        assertEquals(2, page.content.size)
        assertEquals(3, page.totalElements)
        assertEquals(2, page.totalPages)
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val mysql: MySQLContainer = MySQLContainer(DockerImageName.parse("mysql:8.4"))
    }
}
