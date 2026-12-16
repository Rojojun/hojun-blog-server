package com.rojojun.blog.profile.presentation

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice(assignableTypes = [ProfileApi::class])
class ProfileApiExceptionHandler {
    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidProfile(failure: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            failure.message ?: "프로필 입력값이 유효하지 않습니다.",
        )
}
