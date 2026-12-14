package com.rojojun.blog.media.presentation

import com.rojojun.blog.media.application.ImageTooLarge
import com.rojojun.blog.media.application.InvalidImage
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice(assignableTypes = [MediaApi::class])
class MediaApiExceptionHandler {
    @ExceptionHandler(InvalidImage::class)
    fun invalidImage(failure: InvalidImage): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, failure.message ?: "이미지가 유효하지 않습니다.")

    @ExceptionHandler(ImageTooLarge::class)
    fun imageTooLarge(): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "이미지 파일은 10MB 이하여야 합니다.")
}
