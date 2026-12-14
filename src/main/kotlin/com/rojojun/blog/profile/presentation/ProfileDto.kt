package com.rojojun.blog.profile.presentation

import com.rojojun.blog.profile.domain.Profile

class ProfileDto {
    data class PatchRequest(
        val name: String? = null,
        val homeTitle: String? = null,
        val homeDescription: String? = null,
        val headline: String? = null,
        val bio: String? = null,
        val avatarUrl: String? = null,
        val socialLinks: Map<String, String>? = null,
        val siteName: String? = null,
        val logoText: String? = null,
        val logoUrl: String? = null,
    )

    data class Response(
        val name: String,
        val homeTitle: String? = null,
        val homeDescription: String? = null,
        val headline: String?,
        val bio: String?,
        val avatarUrl: String?,
        val socialLinks: Map<String, String>,
        val siteName: String? = null,
        val logoText: String? = null,
        val logoUrl: String? = null,
    ) {
        companion object {
            fun from(profile: Profile): Response = Response(
                name = profile.name,
                homeTitle = profile.homeTitle,
                homeDescription = profile.homeDescription,
                headline = profile.headline,
                bio = profile.bio,
                avatarUrl = profile.avatarUrl,
                socialLinks = profile.socialLinks,
                siteName = profile.siteName,
                logoText = profile.logoText,
                logoUrl = profile.logoUrl,
            )
        }
    }
}
