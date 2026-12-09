package com.rojojun.blog.post

import com.rojojun.blog.post.domain.PostModel
import org.springframework.test.util.ReflectionTestUtils
import java.time.Instant
import java.time.ZoneOffset

internal fun testPost(id: Long = 1): PostModel =
    PostModel(readCount = 0, title = "제목", content = "내용", contentFormat = "MARKDOWN")
        .also {
            ReflectionTestUtils.setField(it, "id", id)
            val now = Instant.EPOCH.atZone(ZoneOffset.UTC)
            ReflectionTestUtils.setField(it, "createdAt", now)
            ReflectionTestUtils.setField(it, "updatedAt", now)
        }
