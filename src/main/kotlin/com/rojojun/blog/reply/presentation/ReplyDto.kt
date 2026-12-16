package com.rojojun.blog.reply.presentation

import com.rojojun.blog.reply.domain.ReplyModel
import java.time.Instant

class ReplyDto {
    class CreateRequest(
        val parentId: Long? = null,
        val authorName: String? = null,
        val password: String? = null,
        val content: String,
    )

    class UpdateRequest(
        val password: String? = null,
        val content: String,
    )

    class DeleteRequest(val password: String? = null)

    data class ListResponse(val content: List<Response>, val totalElements: Long)

    data class Response(
        val id: Long,
        val postId: Long,
        val parentId: Long?,
        val authorName: String,
        val isAuthor: Boolean,
        val content: String,
        val createdAt: Instant,
    ) {
        companion object {
            fun from(reply: ReplyModel): Response = Response(
                id = reply.id,
                postId = reply.postId,
                parentId = reply.parentId,
                authorName = reply.authName,
                isAuthor = reply.isAuthor,
                content = reply.content,
                createdAt = reply.createdAt.toInstant(),
            )
        }
    }
}
