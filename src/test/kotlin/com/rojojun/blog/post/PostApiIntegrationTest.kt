package com.rojojun.blog.post

import com.jayway.jsonpath.JsonPath
import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.presentation.PostDto
import kotlin.test.assertEquals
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
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.io.TempDir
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
    fun `상세 조회만 집계하고 인기순에 반영하되 수정 시각은 유지한다`() {
        val first = postService.createPost(PostDto.CreateRequest(title = "인기검증 A", content = "내용"))
        postService.createPost(PostDto.CreateRequest(title = "인기검증 B", content = "내용"))
        val before = checkNotNull(postService.getAdminPost(first.id))
        for (count in 1..2) {
            mockMvc.get("/api/v1/posts/{slug}", first.slug!!).andExpect {
                status { isOk() }
                jsonPath("$.viewCount") { value(count) }
                jsonPath("$.indexable") { value(true) }
            }
        }
        mockMvc.get("/api/v1/posts") {
            param("q", "인기검증")
            param("sort", "popular")
        }.andExpect {
            status { isOk() }
            jsonPath("$.content[0].id") { value(first.id.toInt()) }
        }
        val after = checkNotNull(postService.getAdminPost(first.id))
        assertEquals(2, after.readCount)
        assertEquals(before.updatedAt, after.updatedAt)
    }

    @Test
    fun `링크 공개 글도 집계하고 삭제된 글은 조회할 수 없다`() {
        val draft = postService.saveDraft(PostDto.Request(title = "링크 공개", content = "내용"))
        val post = checkNotNull(postService.publishPost(draft.id, PostDto.PublishRequest(PostStatus.UNLISTED)))
        mockMvc.get("/api/v1/posts/{slug}", post.slug!!).andExpect {
            status { isOk() }
            jsonPath("$.viewCount") { value(1) }
            jsonPath("$.indexable") { value(false) }
        }
        postService.delete(post.id)
        mockMvc.get("/api/v1/posts/{slug}", post.slug!!).andExpect { status { isNotFound() } }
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

        val tagged = postService.createPost(PostDto.CreateRequest(title = "태그 조회", content = "내용", tags = listOf("Kotlin")))
        mockMvc.get("/api/v1/admin/posts/{id}", tagged.id) {
            header("Authorization", "Bearer $token")
        }.andExpect {
            status { isOk() }
            jsonPath("$.tags[0]") { value("Kotlin") }
        }
        assertEquals(0, postService.getAdminPost(tagged.id)?.readCount)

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
    fun `초안을 저장하고 이어 쓴 뒤 발행할 때까지 공개하지 않는다`() {
        mockMvc.post("/api/v1/admin/posts/drafts") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"초안검증"}"""
        }.andExpect { status { isUnauthorized() } }

        val login = mockMvc.post("/api/v1/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"admin@example.test","password":"test-admin-password"}"""
        }.andReturn().response.contentAsString
        val token = JsonPath.read<String>(login, "$.accessToken")
        fun saveDraft(id: Any, payload: String) = mockMvc.put("/api/v1/admin/posts/{id}/draft", id) {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }

        val created = mockMvc.post("/api/v1/admin/posts/drafts") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = """{"title":"초안검증","tags":["초안태그"]}"""
        }.andExpect {
            status { isCreated() }
            content { json("""{"title":"초안검증","content":"","status":"DRAFT","tags":["초안태그"]}""") }
        }.andReturn().response.contentAsString
        val id = JsonPath.read<Int>(created, "$.id")

        val long = "가".repeat(10_001)
        saveDraft(id, """{"title":"","content":"$long","coverImageUrl":"/cover.png"}""").andExpect {
            status { isOk() }
            jsonPath("$.content") { value(long) }
            jsonPath("$.tags[0]") { value("초안태그") }
        }
        saveDraft(id, """{"title":"초안검증","subtitle":"부제","content":"이어 쓴 본문","tags":[]}""").andExpect {
            status { isOk() }
            jsonPath("$.tags.length()") { value(0) }
        }
        mockMvc.get("/api/v1/admin/posts/{id}", id) {
            header("Authorization", "Bearer $token")
        }.andExpect {
            content { json("""{"title":"초안검증","subtitle":"부제","content":"이어 쓴 본문","status":"DRAFT","tags":[]}""") }
            jsonPath("$.coverImageUrl") { value(null) }
        }
        val current = JsonPath.read<String>(
            saveDraft(id, """{"title":"초안검증","content":"새 기기"}""").andReturn().response.contentAsString, "$.updatedAt",
        )
        val next = JsonPath.read<String>(
            saveDraft(id, """{"title":"초안검증","content":"이어 쓴 본문","expectedUpdatedAt":"$current"}""")
                .andExpect { status { isOk() } }.andReturn().response.contentAsString, "$.updatedAt",
        )
        saveDraft(id, """{"title":"초안검증","content":"오래된 탭","expectedUpdatedAt":"$current"}""").andExpect {
            status { isConflict() }
            jsonPath("$.detail") { value("다른 탭이나 기기에서 먼저 수정된 초안입니다.") }
        }
        mockMvc.get("/api/v1/admin/posts/{id}", id) {
            header("Authorization", "Bearer $token")
        }.andExpect {
            jsonPath("$.content") { value("이어 쓴 본문") }
            jsonPath("$.updatedAt") { value(next) }
        }
        mockMvc.get("/api/v1/posts") { param("q", "초안검증") }
            .andExpect { jsonPath("$.content.length()") { value(0) } }

        postService.publishPost(id.toLong(), PostDto.PublishRequest())
        saveDraft(id, """{"title":"덮어쓰기","content":"덮어쓰기","expectedUpdatedAt":"$current"}""").andExpect { status { isBadRequest() } }
        assertEquals("이어 쓴 본문", postService.getAdminPost(id.toLong())?.content)
        saveDraft(999_999, """{"title":"없음"}""").andExpect { status { isNotFound() } }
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

    @Test
    fun `홈 문구를 수정해도 기존 소개와 링크를 유지한다`() {
        Files.writeString(checkNotNull(directory).resolve("profile.json"), """{"name":"Jun","bio":"소개","socialLinks":{"site":"https://example.org"}}""")
        val payload = """{"homeTitle":"Jun.dev","homeDescription":"첫 줄\n두 번째 줄"}"""
        mockMvc.patch("/api/v1/profile") {
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }.andExpect { status { isUnauthorized() } }

        val login = mockMvc.post("/api/v1/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"admin@example.test","password":"test-admin-password"}"""
        }.andReturn().response.contentAsString
        val token = JsonPath.read<String>(login, "$.accessToken")
        mockMvc.patch("/api/v1/profile") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }.andExpect { status { isOk() } }
        mockMvc.get("/api/v1/profile").andExpect {
            status { isOk() }
            content { json(payload) }
            jsonPath("$.bio") { value("소개") }
            jsonPath("$.socialLinks.site") { value("https://example.org") }
        }
    }

    @Test
    fun `스킬 도감은 저장 순서를 지키고 비공개 항목을 숨기며 잘못된 수정은 반영하지 않는다`() {
        mockMvc.get("/api/v1/skills").andExpect {
            status { isOk() }
            jsonPath("$.skills.length()") { value(15) }
            jsonPath("$.skills[0].name") { value("Kotlin") }
        }
        mockMvc.get("/api/v1/admin/skills").andExpect { status { isUnauthorized() } }
        mockMvc.put("/api/v1/admin/skills") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"skills":[]}"""
        }.andExpect { status { isUnauthorized() } }
        val login = mockMvc.post("/api/v1/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"admin@example.test","password":"test-admin-password"}"""
        }.andReturn().response.contentAsString
        val token = JsonPath.read<String>(login, "$.accessToken")
        val item = """{"id":"a","name":"Rust","group":"언어","level":"관심","focus":"","visible":true,
            "character":{"model":"cat","expression":"calm","color":"#ffaa00","accessory":"none"},
            "stats":[{"label":"소유권","value":75}]}"""
        val hidden = item.replace("\"a\"", "\"b\"").replace("Rust", "Zig").replace("true", "false")
        fun save(payload: String) = mockMvc.put("/api/v1/admin/skills") {
            header("Authorization", "Bearer $token")
            contentType = MediaType.APPLICATION_JSON
            content = payload
        }
        save("""{"skills":[$hidden,$item]}""").andExpect { status { isOk() } }
        save("""{"skills":[$item,$item]}""").andExpect { status { isBadRequest() } }
        save("""{"skills":[${item.replace("75", "101")}]}""").andExpect { status { isBadRequest() } }
        mockMvc.get("/api/v1/admin/skills") {
            header("Authorization", "Bearer $token")
        }.andExpect {
            jsonPath("$.skills[0].name") { value("Zig") }
            jsonPath("$.skills[1].stats[0].value") { value(75) }
        }
        mockMvc.get("/api/v1/skills").andExpect {
            jsonPath("$.skills.length()") { value(1) }
            jsonPath("$.skills[0].name") { value("Rust") }
        }
        save("""{"skills":[]}""").andExpect { status { isOk() } }
        mockMvc.get("/api/v1/skills").andExpect { jsonPath("$.skills.length()") { value(0) } }
    }

    companion object {
        @TempDir
        @JvmField
        var directory: Path? = null


        @DynamicPropertySource
        @JvmStatic
        fun authProperties(properties: DynamicPropertyRegistry) {
            properties.add("blog.skills.file") { checkNotNull(directory).resolve("skills.json").toString() }
            properties.add("blog.profile.file") { checkNotNull(directory).resolve("profile.json").toString() }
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
