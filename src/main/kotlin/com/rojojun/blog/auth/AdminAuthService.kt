package com.rojojun.blog.auth

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

@Service
class AdminAuthService(
    private val config: AdminAuthProperties,
    private val passwordEncoder: BCryptPasswordEncoder,
    private val jwtEncoder: JwtEncoder,
) {
    private val sessions = mutableMapOf<String, AdminSession>()
    private val random = SecureRandom()
    private val base64 = Base64.getUrlEncoder().withoutPadding()

    fun login(email: String, password: String): AdminTokens? {
        if (!config.enabled || password.toByteArray().size !in 1..72) return null
        if (!passwordEncoder.matches(password, config.passwordHash) || email != config.email) return null

        return synchronized(sessions) {
            val now = Instant.now()
            sessions.values.removeIf { !it.expiresAt.isAfter(now) }
            issue(UUID.randomUUID().toString(), now, now.plus(REFRESH_TTL))
        }
    }

    fun refresh(refreshToken: String): AdminTokens? {
        if (!config.enabled || refreshToken.length != 43) return null
        val digest = digest(refreshToken)
        return synchronized(sessions) {
            val now = Instant.now()
            sessions.values.removeIf { !it.expiresAt.isAfter(now) }
            val session = sessions.entries.firstOrNull { it.value.refreshDigest == digest }
                ?: return@synchronized null
            issue(session.key, now, session.value.expiresAt)
        }
    }

    fun logout(sessionId: String) {
        synchronized(sessions) { sessions.remove(sessionId) }
    }

    fun isActive(sessionId: String?): Boolean =
        synchronized(sessions) { sessions[sessionId]?.expiresAt?.isAfter(Instant.now()) == true }

    private fun issue(sessionId: String, now: Instant, refreshExpiry: Instant): AdminTokens {
        val expiresIn = minOf(ACCESS_TTL.seconds, Duration.between(now, refreshExpiry).seconds)
        val claims = JwtClaimsSet.builder()
            .issuer(ISSUER)
            .subject("admin")
            .issuedAt(now)
            .expiresAt(now.plusSeconds(expiresIn))
            .id(UUID.randomUUID().toString())
            .claim("scope", "admin")
            .claim("sid", sessionId)
            .build()
        val header = JwsHeader.with(MacAlgorithm.HS256).build()
        val accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        val refreshToken = base64.encodeToString(ByteArray(32).also(random::nextBytes))
        sessions[sessionId] = AdminSession(digest(refreshToken), refreshExpiry)
        return AdminTokens(accessToken, refreshToken, expiresIn)
    }

    private fun digest(token: String): String =
        base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(token.toByteArray()))

    private data class AdminSession(val refreshDigest: String, val expiresAt: Instant)

    private companion object {
        val ACCESS_TTL = Duration.ofHours(1)
        val REFRESH_TTL = Duration.ofDays(7)
    }
}

data class AdminTokens(val accessToken: String, val refreshToken: String, val expiresIn: Long)
