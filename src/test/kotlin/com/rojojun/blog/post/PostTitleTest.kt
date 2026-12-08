package com.rojojun.blog.post

import arrow.core.getOrElse
import arrow.core.left
import com.rojojun.blog.post.domain.PostTitle
import kotlin.test.Test
import kotlin.test.assertEquals

class PostTitleTest {

    @Test
    fun `공백이 아니고 100자 이하면 PostTitle을 반환한다`() {
        val result = PostTitle("제목")

        val title = result.getOrElse { error("검증을 통과해야 한다: $it") }
        assertEquals("제목", title.title)
    }

    @Test
    fun `공백이면 BlankTitle 에러를 반환한다`() {
        val result = PostTitle(" ")

        assertEquals(PostError.BlankTitle.left(), result)
    }

    @Test
    fun `100자를 초과하면 TitleTooLong 에러를 반환한다`() {
        val result = PostTitle("가".repeat(101))

        assertEquals(PostError.TitleTooLong(100).left(), result)
    }
}
