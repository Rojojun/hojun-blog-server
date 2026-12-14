package com.rojojun.blog.reply.service

import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.post.persistence.PostJpaRepository
import com.rojojun.blog.reply.domain.ReplyModel
import com.rojojun.blog.reply.persistence.ReplyJpaRepository
import com.rojojun.blog.reply.presentation.ReplyDto
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReplyService(
    private val replyRepository: ReplyJpaRepository,
    private val postJpaRepository: PostJpaRepository,
    private val passwordEncoder: BCryptPasswordEncoder,
) {
    @Transactional(readOnly = true)
    fun list(postId: Long, pageable: Pageable): Page<ReplyModel> {
        ensurePostIsVisible(postId)
        return replyRepository.findAllByPostIdAndDeletedAtIsNull(postId, pageable)
    }

    @Transactional
    fun create(postId: Long, request: ReplyDto.CreateRequest, isAdmin: Boolean): ReplyModel {
        ensurePostIsVisible(postId)
        request.parentId?.let { id ->
            val parent = replyRepository.findByIdAndDeletedAtIsNull(id)
            require(parent?.postId == postId) { "같은 글의 활성 댓글에만 답글을 달 수 있습니다." }
        }

        val name = if (isAdmin) "작성자" else
            requireNotNull(request.authorName) { "닉네임이 필요합니다." }
        val passwordHash = if (isAdmin) null else {
            val password = requireNotNull(request.password) { "댓글 비밀번호가 필요합니다." }
            require(validPassword(password)) { "댓글 비밀번호는 공백일 수 없고 72바이트 이하여야 합니다." }
            checkNotNull(passwordEncoder.encode(password))
        }

        return replyRepository.save(
            ReplyModel(
                postId = postId,
                parentId = request.parentId,
                authName = name,
                isAuthor = isAdmin,
                content = request.content,
                passwordHash = passwordHash,
            ),
        )
    }

    @Transactional
    fun update(id: Long, request: ReplyDto.UpdateRequest, isAdmin: Boolean): ReplyModel =
        findEditable(id, request.password, isAdmin).also { it.edit(request.content) }

    @Transactional
    fun delete(id: Long, password: String?, isAdmin: Boolean) {
        findEditable(id, password, isAdmin).delete()
    }

    private fun findEditable(id: Long, password: String?, isAdmin: Boolean): ReplyModel {
        val reply = replyRepository.findActiveForUpdate(id) ?: throw ReplyNotFoundException()
        ensurePostIsVisible(reply.postId)
        if (isAdmin) return reply

        val hash = reply.passwordHash ?: throw ReplyForbiddenException()
        val rawPassword = password?.takeIf(::validPassword) ?: throw ReplyForbiddenException()
        if (!passwordEncoder.matches(rawPassword, hash)) throw ReplyForbiddenException()
        return reply
    }

    private fun ensurePostIsVisible(postId: Long) {
        val visible = postJpaRepository.existsByIdAndStatusInAndDeletedAtIsNull(postId, PUBLIC_STATUSES)
        if (!visible) throw ReplyNotFoundException()
    }

    private fun validPassword(password: String): Boolean =
        password.isNotBlank() && password.toByteArray(Charsets.UTF_8).size <= 72

    private companion object {
        val PUBLIC_STATUSES = setOf(PostStatus.PUBLISHED, PostStatus.UNLISTED)
    }
}

class ReplyNotFoundException : RuntimeException()
class ReplyForbiddenException : RuntimeException()
