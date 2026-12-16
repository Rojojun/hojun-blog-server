package com.rojojun.blog.clap.presentation

import com.rojojun.blog.clap.application.ClapService
import com.rojojun.blog.clap.application.ClapService.Companion.MAX_CLAPS_PER_POST
import jakarta.servlet.http.HttpServletRequest
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseCookie
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.CookieValue
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.util.UUID

private const val VISITOR_COOKIE = "blog_visitor"

@RestController
class ClapApi(
    private val clapService: ClapService,
    @param:Value("\${blog.claps.secure-cookie}") private val secureCookie: Boolean,
) {
    @PostMapping("/api/v1/posts/{postId}/claps")
    fun add(
        @PathVariable postId: Long,
        @RequestBody request: ClapDto.Request,
        @CookieValue(name = VISITOR_COOKIE, required = false) cookie: String?,
        servletRequest: HttpServletRequest,
    ): ResponseEntity<ClapDto.Response> {
        if (request.count !in 1..MAX_CLAPS_PER_POST) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "박수 개수는 1~50이어야 합니다.")
        }

        val existingVisitor = cookie?.let { value ->
            runCatching { UUID.fromString(value) }.getOrNull()
                ?.takeIf { it.toString().equals(value, ignoreCase = true) }
        }
        val visitorId = existingVisitor ?: UUID.randomUUID()
        val total = clapService.addClaps(postId, visitorId, request.count)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)
        val response = ResponseEntity.ok()

        if (existingVisitor == null) {
            val visitorCookie = ResponseCookie.from(VISITOR_COOKIE, visitorId.toString())
                .httpOnly(true)
                .secure(secureCookie || servletRequest.isSecure)
                .sameSite("Lax")
                .path("/api/v1/posts")
                .maxAge(Duration.ofDays(365))
                .build()
            response.header(HttpHeaders.SET_COOKIE, visitorCookie.toString())
        }

        return response.body(ClapDto.Response(postId, total))
    }
}
