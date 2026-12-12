package com.rojojun.blog.post

import com.jayway.jsonpath.JsonPath
import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.presentation.PostDto
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.Base64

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

        mockMvc.get("/api/v1/posts/{slug}", post.slug!!)
            .andExpect {
                status { isOk() }
                content { json("""{"id":${post.id},"title":"제목","content":"내용"}""") }
            }
    }

    @Test
    fun `관리자 토큰으로만 글을 생성할 수 있다`() {
        val payload = """{"title":"제목","content":"내용","slug":"created"}"""
        mockMvc.post("/api/v1/admin/posts") {
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }.andExpect { status { isUnauthorized() } }

        val login = mockMvc.post("/api/v1/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"admin@example.test","password":"test-admin-password"}"""
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        val token = JsonPath.read<String>(login, "$.accessToken")
        val refreshToken = JsonPath.read<String>(login, "$.refreshToken")

        mockMvc.post("/api/v1/admin/posts") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json("""{"title":"제목","content":"내용","readCount":0,"status":"PUBLISHED"}""") }
        }

        val refreshed = mockMvc.post("/api/v1/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$refreshToken"}"""
        }.andExpect { status { isOk() } }.andReturn().response.contentAsString
        val nextAccessToken = JsonPath.read<String>(refreshed, "$.accessToken")
        val nextRefreshToken = JsonPath.read<String>(refreshed, "$.refreshToken")

        mockMvc.post("/api/v1/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$refreshToken"}"""
        }.andExpect { status { isUnauthorized() } }

        mockMvc.post("/api/v1/auth/logout") {
            header("Authorization", "Bearer $nextAccessToken")
        }.andExpect { status { isNoContent() } }

        mockMvc.get("/api/v1/admin/posts") {
            header("Authorization", "Bearer $nextAccessToken")
        }.andExpect { status { isUnauthorized() } }

        mockMvc.post("/api/v1/auth/refresh") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"refreshToken":"$nextRefreshToken"}"""
        }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `존재하지 않는 slug로 조회하면 404를 반환한다`() {
        mockMvc.get("/api/v1/posts/{slug}", "missing")
            .andExpect { status { isNotFound() } }
    }

    @Test
    fun `글 목록을 조회하면 페이지 정보를 포함해 반환한다`() {
        postService.createPost(PostDto.CreateRequest(title = "제목1", content = "내용1"))
        postService.createPost(PostDto.CreateRequest(title = "제목2", content = "내용2"))

        mockMvc.get("/api/v1/posts") {
            param("page", "0")
            param("size", "1")
        }.andExpect {
            status { isOk() }
            jsonPath("$.content.length()") { value(1) }
        }
    }

    companion object {
        @DynamicPropertySource
        @JvmStatic
        fun authProperties(properties: DynamicPropertyRegistry) {
            properties.add("blog.auth.email") { "admin@example.test" }
            val passwordHash = checkNotNull(BCryptPasswordEncoder(4).encode("test-admin-password"))
            properties.add("blog.auth.password-hash") { passwordHash }
            properties.add("blog.auth.signing-key") { Base64.getEncoder().encodeToString(ByteArray(32) { 42 }) }
        }

        @Container
        @JvmStatic
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:17")
    }
}
