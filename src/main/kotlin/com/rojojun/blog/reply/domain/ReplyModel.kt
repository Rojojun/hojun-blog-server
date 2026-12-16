package com.rojojun.blog.reply.domain

import com.rojojun.blog.common.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Entity
@Table(name = "post_responses")
class ReplyModel(
    postId: Long,
    parentId: Long?,
    authName: String,
    isAuthor: Boolean,
    content: String,
    passwordHash: String?,
) : BaseEntity() {
    @field:Column(nullable = false, updatable = false)
    var postId: Long = postId
        protected set

    @field:Column(updatable = false)
    var parentId: Long? = parentId
        protected set

    @field:Column(name = "author_name", columnDefinition = "text", nullable = false, updatable = false)
    var authName: String = authName.trim()
        protected set

    @field:Column(name = "is_author", nullable = false, updatable = false)
    var isAuthor: Boolean = isAuthor
        protected set

    @field:Column(columnDefinition = "text", nullable = false)
    var content: String = content.trim()
        protected set

    @field:Column(length = 60, updatable = false)
    var passwordHash: String? = passwordHash
        protected set

    init {
        require(this.authName.length in 1..80) { "닉네임은 1~80자여야 합니다." }
        validateContent(this.content)
        require(isAuthor == (passwordHash == null)) { "댓글 작성자 정보가 유효하지 않습니다." }
    }

    fun edit(content: String) {
        val text = content.trim()
        validateContent(text)
        this.content = text
    }

    private fun validateContent(content: String) {
        require(content.length in 1..2_000) { "댓글 내용은 1~2000자여야 합니다." }
    }
}
