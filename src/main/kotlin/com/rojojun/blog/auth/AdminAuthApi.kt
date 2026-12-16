package com.rojojun.blog.auth

import org.springframework.http.CacheControl
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/v1/auth")
class AdminAuthApi(private val authService: AdminAuthService) {
    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<AdminTokens> =
        tokenResponse(authService.login(request.email, request.password))

    @PostMapping("/refresh")
    fun refresh(@RequestBody request: RefreshRequest): ResponseEntity<AdminTokens> =
        tokenResponse(authService.refresh(request.refreshToken))

    @PostMapping("/logout")
    fun logout(@AuthenticationPrincipal jwt: Jwt): ResponseEntity<Void> {
        val sessionId = jwt.getClaimAsString("sid")
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED)
        authService.logout(sessionId)
        return ResponseEntity.noContent().build()
    }

    private fun tokenResponse(tokens: AdminTokens?): ResponseEntity<AdminTokens> =
        ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(tokens ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED))

    class LoginRequest(val email: String, val password: String)
    class RefreshRequest(val refreshToken: String)
}
