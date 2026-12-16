package com.rojojun.blog.profile.application

import com.rojojun.blog.profile.domain.Profile
import com.rojojun.blog.profile.persistence.ProfileJsonRepository
import com.rojojun.blog.profile.presentation.ProfileDto
import org.springframework.stereotype.Service
import java.net.URI

@Service
class ProfileService(private val repository: ProfileJsonRepository) {
    private val writeLock = Any()

    fun getProfile(): Profile? = repository.find()

    fun updateProfile(request: ProfileDto.PatchRequest): Profile = synchronized(writeLock) {
        val current = repository.find()
        val name = request.name?.trim() ?: current?.name
        require(!name.isNullOrBlank()) { "이름은 비울 수 없습니다." }

        val homeTitle = request.homeTitle?.trim() ?: current?.homeTitle
        val homeDescription = request.homeDescription?.trim() ?: current?.homeDescription
        require(homeTitle == null || homeTitle.length in 1..80) { "홈 제목은 1~80자여야 합니다." }
        require(homeDescription == null || homeDescription.length <= 300) { "홈 설명은 300자 이하여야 합니다." }

        val siteName = updateText(request.siteName?.trim(), current?.siteName)
        val logoText = updateText(request.logoText?.trim(), current?.logoText)
        require(siteName == null || siteName.length <= 40) { "사이트 이름은 40자 이하여야 합니다." }
        require(logoText == null || logoText.length <= 3) { "로고 문자는 3자 이하여야 합니다." }

        val socialLinks = request.socialLinks ?: current?.socialLinks.orEmpty()
        request.socialLinks?.forEach { (key, value) ->
            val uri = parseLink(value)
            val isEmailLink = key == "email" && uri.scheme.equals("mailto", ignoreCase = true) &&
                !uri.schemeSpecificPart.isNullOrBlank()
            require(uri.isWebUrl() || isEmailLink) { "소셜 링크 주소가 유효하지 않습니다." }
        }

        repository.save(
            Profile(
                name = name,
                homeTitle = homeTitle,
                homeDescription = homeDescription,
                headline = updateText(request.headline, current?.headline),
                bio = updateText(request.bio, current?.bio),
                siteName = siteName,
                logoText = logoText,
                logoUrl = imageUrl(request.logoUrl, current?.logoUrl),
                avatarUrl = imageUrl(request.avatarUrl, current?.avatarUrl),
                socialLinks = socialLinks,
            ),
        )
    }

    private fun imageUrl(value: String?, current: String?): String? {
        if (value == null) return current
        val url = value.trim().ifEmpty { return null }
        val uri = parseLink(url)
        require(uri.isWebUrl() || (url.startsWith('/') && !url.startsWith("//"))) {
            "이미지 주소는 사이트 내부 경로 또는 HTTP(S) 주소여야 합니다."
        }
        return url
    }

    private fun updateText(value: String?, current: String?): String? =
        if (value == null) current else value.ifBlank { null }

    private fun parseLink(value: String): URI = try {
        URI.create(value)
    } catch (_: IllegalArgumentException) {
        throw IllegalArgumentException("URL 형식이 유효하지 않습니다.")
    }

    private fun URI.isWebUrl(): Boolean =
        (scheme.equals("http", ignoreCase = true) || scheme.equals("https", ignoreCase = true)) &&
            host != null && userInfo == null
}
