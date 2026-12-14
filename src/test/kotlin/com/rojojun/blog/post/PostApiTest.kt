package com.rojojun.blog.post

import com.rojojun.blog.post.application.PostService
import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.presentation.PostApi
import com.rojojun.blog.post.presentation.PostApiExceptionHandler
import com.rojojun.blog.post.presentation.PostDto
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PostApiTest {
    private val service = mock(PostService::class.java)
    private val api = PostApi(service)

    @Test
    fun `글 생성 요청은 201과 발행된 글을 반환한다`() {
        val request = PostDto.CreateRequest(title = "제목", content = "내용")
        val published = testPost().apply {
            publish(PostStatus.PUBLISHED, "제목", createdAt)
        }
        `when`(service.createPost(request)).thenReturn(published)

        val response = api.post(request)
        assertEquals(HttpStatus.CREATED, response.statusCode)
        assertEquals(PostStatus.PUBLISHED, response.body?.status)
        assertEquals("/api/v1/admin/posts/1", response.headers.location.toString())
    }

    @Test
    fun `발행 입력이 잘못되면 공통 오류 처리에서 400으로 변환한다`() {
        val request = PostDto.PublishRequest()
        `when`(service.publishPost(1, request)).thenThrow(IllegalArgumentException("제목"))
        val failure = assertFailsWith<IllegalArgumentException> { api.publish(1, request) }
        assertEquals(HttpStatus.BAD_REQUEST.value(), PostApiExceptionHandler().invalidPost(failure).status)
    }

    @Test
    fun `존재하는 글은 200으로 응답하고 없으면 404로 응답한다`() {
        `when`(service.getAdminPost(1)).thenReturn(testPost())
        assertEquals(HttpStatus.OK, api.getPost(1).statusCode)
        assertEquals(HttpStatus.NOT_FOUND, api.getPost(999).statusCode)
    }

    @Test
    fun `글 목록을 페이지로 반환한다`() {
        val pageable = PageRequest.of(0, 10)
        `when`(service.getAdminPosts(null, pageable)).thenReturn(PageImpl(listOf(testPost())))
        assertEquals(listOf(1L), api.getPosts(pageable).body?.content?.map { it.id })
    }
}
