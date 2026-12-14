package com.rojojun.blog.post.presentation

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice(assignableTypes = [PostApi::class])
class PostApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidPost(failure: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, failure.message ?: "글 입력값이 유효하지 않습니다.")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun conflictingPost(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "글을 저장할 수 없습니다. slug를 확인해 주세요.")
}
