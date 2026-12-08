package com.rojojun.blog.post

import arrow.core.getOrElse
import arrow.core.left
import com.rojojun.blog.post.domain.PostContent
import kotlin.test.Test
import kotlin.test.assertEquals

class PostContentTest {

    @Test
    fun `공백이 아니고 5000자 이하면 PostContent를 반환한다`() {
        val result = PostContent("내용")

        val content = result.getOrElse { error("검증을 통과해야 한다: $it") }
        assertEquals("내용", content.content)
    }

    @Test
    fun `공백이면 BlankContent 에러를 반환한다`() {
        val result = PostContent(" ")

        assertEquals(PostError.BlankContent.left(), result)
    }

    @Test
    fun `5000자를 초과하면 ContentTooLong 에러를 반환한다`() {
        val result = PostContent("가".repeat(5_001))

        assertEquals(PostError.ContentTooLong(5_000).left(), result)
    }
}
