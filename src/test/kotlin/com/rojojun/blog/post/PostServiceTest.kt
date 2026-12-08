package com.rojojun.blog.post

import arrow.core.left
import arrow.core.right
import com.rojojun.blog.post.domain.NewDraft
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import kotlin.test.Test
import kotlin.test.assertEquals

class PostServiceTest {

    @Test
    fun `제목이 공백이면 BlankTitle 에러를 반환한다`() {
        val command = PostCommand(title = " ", content = "내용")
        val repository = FakePostRepository()

        val result = PostService(repository).createPost(command)

        assertEquals(PostError.BlankTitle.left(), result)
    }

    @Test
    fun `본문이 공백이면 BlankContent 에러를 반환한다`() {
        val command = PostCommand(title = "제목", content = " ")
        val repository = FakePostRepository()

        val result = PostService(repository).createPost(command)

        assertEquals(PostError.BlankContent.left(), result)
    }

    @Test
    fun `command를 model로 변환해 post를 생성한다`() {
        val command = PostCommand(
            title = "CommandToModel 써보기",
            content = "fun interface를 호출한다.",
        )

        val draft = testDraft(id = 42)
        val savedPosts = mutableListOf<NewDraft>()
        val repository = FakePostRepository(onInsert = { post ->
            savedPosts.add(post)
            draft.right()
        })

        val issuedPost = PostService(repository).createPost(command)

        assertEquals(PostView(draft, readCount = 0).right(), issuedPost)
        val savedPost = savedPosts.single()
        assertEquals(command.title, savedPost.title)
        assertEquals(command.content, savedPost.content)
    }

    @Test
    fun `존재하는 id로 조회하면 PostView를 반환한다`() {
        val issued = PostView(testDraft(), readCount = 3)
        val repository = FakePostRepository(onFindPost = { id -> issued.takeIf { id == 1 } })

        val result = PostService(repository).getPost(1)

        assertEquals(issued.right(), result)
    }

    @Test
    fun `존재하지 않는 id로 조회하면 PostNotFound 에러를 반환한다`() {
        val repository = FakePostRepository(onFindPost = { null })

        val result = PostService(repository).getPost(999)

        assertEquals(PostError.PostNotFound.left(), result)
    }

    @Test
    fun `getPosts는 저장소가 반환한 페이지를 그대로 반환한다`() {
        val issued = PostView(testDraft(), readCount = 0)
        val page = PageImpl(listOf(issued))
        val repository = FakePostRepository(onFindPosts = { page })

        val result = PostService(repository).getPosts(PageRequest.of(0, 10))

        assertEquals(page, result)
    }
}
