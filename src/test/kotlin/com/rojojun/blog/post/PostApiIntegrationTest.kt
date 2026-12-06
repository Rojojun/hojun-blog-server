package com.rojojun.blog.post

import arrow.core.getOrElse
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.mysql.MySQLContainer
import org.testcontainers.utility.DockerImageName

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class PostApiIntegrationTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var postService: PostService

    @Test
    fun `저장된 글을 조회하면 200과 PostResponse를 반환한다`() {
        val issued = postService.createPost(PostCommand(title = "제목", content = "내용"))
            .getOrElse { error("생성에 성공해야 한다: $it") }

        mockMvc.get("/posts/{id}", issued.id)
            .andExpect {
                status { isOk() }
                content { json("""{"id":${issued.id},"title":"제목","content":"내용"}""") }
            }
    }

    @Test
    fun `유효한 요청으로 글을 생성하면 201과 PostResponse를 반환한다`() {
        mockMvc.post("/posts") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"제목","content":"내용"}"""
        }.andExpect {
            status { isCreated() }
            content { json("""{"title":"제목","content":"내용","readCount":1}""") }
        }
    }

    @Test
    fun `존재하지 않는 id로 조회하면 404를 반환한다`() {
        mockMvc.get("/posts/{id}", -1)
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `글 목록을 조회하면 페이지 정보를 포함해 반환한다`() {
        postService.createPost(PostCommand(title = "제목1", content = "내용1"))
            .getOrElse { error("생성에 성공해야 한다: $it") }
        postService.createPost(PostCommand(title = "제목2", content = "내용2"))
            .getOrElse { error("생성에 성공해야 한다: $it") }

        mockMvc.get("/posts") {
            param("page", "0")
            param("size", "1")
        }.andExpect {
            status { isOk() }
            jsonPath("$.content.length()") { value(1) }
        }
    }

    companion object {
        @Container
        @JvmStatic
        @ServiceConnection
        val mysql: MySQLContainer = MySQLContainer(DockerImageName.parse("mysql:8.4"))
    }
}
