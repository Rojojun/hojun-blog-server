package com.rojojun.blog.reply.presentation

import com.rojojun.blog.reply.service.ReplyForbiddenException
import com.rojojun.blog.reply.service.ReplyNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice(assignableTypes = [ReplyApi::class])
class ReplyApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidInput(failure: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, failure.message ?: "댓글 입력값이 유효하지 않습니다.")

    @ExceptionHandler(ReplyNotFoundException::class)
    fun notFound(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "글 또는 댓글을 찾을 수 없습니다.")

    @ExceptionHandler(ReplyForbiddenException::class)
    fun forbidden(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "댓글을 수정하거나 삭제할 권한이 없습니다.")
}
