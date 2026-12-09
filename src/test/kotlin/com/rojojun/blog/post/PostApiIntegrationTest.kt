package com.rojojun.blog.post

import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.presentation.PostDto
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
import org.testcontainers.postgresql.PostgreSQLContainer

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
        val post = postService.createPost(PostDto.CreateRequest(title = "제목", content = "내용", slug = "detail"))

        mockMvc.get("/posts/{id}", post.id)
            .andExpect {
                status { isOk() }
                content { json("""{"id":${post.id},"title":"제목","content":"내용"}""") }
            }
    }

    @Test
    fun `유효한 요청으로 글을 생성하면 201과 PostResponse를 반환한다`() {
        mockMvc.post("/posts") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"제목","content":"내용","slug":"created"}"""
        }.andExpect {
            status { isCreated() }
            content { json("""{"title":"제목","content":"내용","readCount":0,"status":"PUBLISHED"}""") }
        }
    }

    @Test
    fun `존재하지 않는 id로 조회하면 404를 반환한다`() {
        mockMvc.get("/posts/{id}", -1)
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `글 목록을 조회하면 페이지 정보를 포함해 반환한다`() {
        postService.createPost(PostDto.CreateRequest(title = "제목1", content = "내용1"))
        postService.createPost(PostDto.CreateRequest(title = "제목2", content = "내용2"))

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
        val postgres = PostgreSQLContainer("postgres:17")
    }
}
