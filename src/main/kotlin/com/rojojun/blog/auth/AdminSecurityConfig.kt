package com.rojojun.blog.auth

import jakarta.servlet.DispatcherType
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.Customizer
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.web.SecurityFilterChain
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

@ConfigurationProperties("blog.auth")
class AdminAuthProperties(
    val email: String = "",
    val passwordHash: String = "",
    val signingKey: String = "",
) {
    val enabled: Boolean
        get() = email.isNotBlank() && passwordHash.isNotBlank()

    init {
        require(email.isBlank() == passwordHash.isBlank()) {
            "Set both BLOG_ADMIN_EMAIL and BLOG_ADMIN_PASSWORD_HASH."
        }
        require(!enabled || signingKey.isNotBlank()) {
            "Set BLOG_AUTH_SIGNING_KEY to enable administrator login."
        }
    }
}

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AdminAuthProperties::class)
class AdminSecurityConfig {
    @Bean
    fun passwordEncoder() = BCryptPasswordEncoder()

    @Bean
    fun signingKey(config: AdminAuthProperties): SecretKey {
        val bytes = if (config.signingKey.isBlank()) {
            ByteArray(32).also(SecureRandom()::nextBytes)
        } else {
            Base64.getDecoder().decode(config.signingKey)
        }
        require(bytes.size >= 32) { "BLOG_AUTH_SIGNING_KEY must contain at least 32 Base64-encoded bytes." }
        return SecretKeySpec(bytes, "HmacSHA256")
    }

    @Bean
    fun jwtEncoder(key: SecretKey): JwtEncoder =
        NimbusJwtEncoder.withSecretKey(key).algorithm(MacAlgorithm.HS256).build()

    @Bean
    fun jwtDecoder(key: SecretKey, authService: AdminAuthService): JwtDecoder {
        val sessionValidator = OAuth2TokenValidator<Jwt> { jwt ->
            if (jwt.subject == "admin" && authService.isActive(jwt.getClaimAsString("sid"))) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(OAuth2Error("invalid_token"))
            }
        }
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build().apply {
            setJwtValidator(DelegatingOAuth2TokenValidator(
                JwtValidators.createDefaultWithIssuer(ISSUER),
                sessionValidator,
            ))
        }
    }

    @Bean
    fun apiSecurity(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/posts", "/api/v1/posts/*", "/posts", "/posts/*")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/media/*")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/profile")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/tags", "/api/v1/skills")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/posts/*/claps")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/posts/*/responses")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/v1/posts/*/responses")
                    .permitAll()
                    .requestMatchers(HttpMethod.PATCH, "/api/v1/responses/*")
                    .permitAll()
                    .requestMatchers(HttpMethod.DELETE, "/api/v1/responses/*")
                    .permitAll()
                    .requestMatchers(HttpMethod.PATCH, "/api/v1/profile")
                    .hasAuthority("SCOPE_admin")
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/refresh")
                    .permitAll()
                    .requestMatchers("/api/v1/admin/**", "/api/v1/auth/logout")
                    .hasAuthority("SCOPE_admin")
                    .anyRequest().denyAll()
            }
            .oauth2ResourceServer { it.jwt(Customizer.withDefaults()) }
            .build()
}

internal const val ISSUER = "hojun-blog"
