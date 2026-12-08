package com.rojojun.blog.post

import com.rojojun.blog.post.domain.Post
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.HttpStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class PostApiTest {

    @Test
    fun `유효한 커맨드면 201 Created와 생성된 글을 반환한다`() {
        val issued = Post.IssuedPost(id = 1, readCount = 1, writingPost = testWritingPost())
        val repository = FakePostRepository(onSave = { issued })
        val api = PostApi(PostService(repository))

        val response = api.post(PostCommand(title = "제목", content = "내용"))

        assertEquals(HttpStatus.CREATED, response.statusCode)
        assertEquals(
            PostResponse(
                id = issued.id,
                readCount = issued.readCount,
                createdAt = issued.createdAt,
                updatedAt = issued.updatedAt,
                title = issued.writingPost.title.title,
                content = issued.writingPost.content.content,
            ),
            response.body,
        )
    }

    @Test
    fun `제목이 공백이면 400 Bad Request와 에러를 반환한다`() {
        val repository = FakePostRepository()
        val api = PostApi(PostService(repository))

        val response = api.post(PostCommand(title = " ", content = "내용"))

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(PostError.BlankTitle, response.body)
    }

    @Test
    fun `존재하는 id면 200 OK와 PostResponse를 반환한다`() {
        val issued = Post.IssuedPost(id = 1, readCount = 3, writingPost = testWritingPost(title = "제목", content = "내용"))
        val repository = FakePostRepository(onFindPost = { issued })
        val api = PostApi(PostService(repository))

        val response = api.getPost(1)

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            PostResponse(
                id = 1,
                readCount = 3,
                createdAt = issued.createdAt,
                updatedAt = issued.updatedAt,
                title = "제목",
                content = "내용",
            ),
            response.body,
        )
    }

    @Test
    fun `존재하지 않는 id면 404 Not Found를 반환한다`() {
        val repository = FakePostRepository(onFindPost = { null })
        val api = PostApi(PostService(repository))

        val response = api.getPost(999)

        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
    }

    @Test
    fun `글 목록을 조회하면 200과 PostResponse 페이지를 반환한다`() {
        val issued = Post.IssuedPost(id = 1, readCount = 0, writingPost = testWritingPost(title = "제목", content = "내용"))
        val repository = FakePostRepository(onFindPosts = { PageImpl(listOf(issued)) })
        val api = PostApi(PostService(repository))

        val response = api.getPosts(PageRequest.of(0, 10))

        assertEquals(HttpStatus.OK, response.statusCode)
        assertEquals(
            listOf(
                PostResponse(
                    id = issued.id,
                    readCount = issued.readCount,
                    createdAt = issued.createdAt,
                    updatedAt = issued.updatedAt,
                    title = "제목",
                    content = "내용",
                ),
            ),
            response.body?.content,
        )
    }
}
