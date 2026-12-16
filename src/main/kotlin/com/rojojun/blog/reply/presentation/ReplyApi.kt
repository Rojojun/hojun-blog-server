package com.rojojun.blog.reply.presentation

import com.rojojun.blog.reply.service.ReplyService
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
class ReplyApi(private val replyService: ReplyService) {
    @GetMapping("/api/v1/posts/{postId}/responses")
    fun list(
        @PathVariable postId: Long,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ReplyDto.ListResponse {
        require(page >= 0 && size in 1..100) { "페이지는 0 이상, 크기는 1~100이어야 합니다." }
        val replies = replyService.list(postId, PageRequest.of(page, size, Sort.by("id")))
        return ReplyDto.ListResponse(replies.content.map(ReplyDto.Response::from), replies.totalElements)
    }

    @PostMapping("/api/v1/posts/{postId}/responses")
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @PathVariable postId: Long,
        @RequestBody request: ReplyDto.CreateRequest,
        authentication: Authentication?,
    ): ReplyDto.Response =
        ReplyDto.Response.from(replyService.create(postId, request, authentication.isBlogAdmin))

    @PatchMapping("/api/v1/responses/{responseId}")
    fun update(
        @PathVariable responseId: Long,
        @RequestBody request: ReplyDto.UpdateRequest,
        authentication: Authentication?,
    ): ReplyDto.Response =
        ReplyDto.Response.from(replyService.update(responseId, request, authentication.isBlogAdmin))

    @DeleteMapping("/api/v1/responses/{responseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(
        @PathVariable responseId: Long,
        @RequestBody(required = false) request: ReplyDto.DeleteRequest?,
        authentication: Authentication?,
    ) {
        replyService.delete(responseId, request?.password, authentication.isBlogAdmin)
    }
}

private val Authentication?.isBlogAdmin: Boolean
    get() = this?.authorities?.any { it.authority == "SCOPE_admin" } == true
