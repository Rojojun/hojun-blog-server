package com.rojojun.blog.profile.domain

data class Profile(
    val name: String,
    val homeTitle: String? = null,
    val homeDescription: String? = null,
    val headline: String? = null,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val socialLinks: Map<String, String> = emptyMap(),
    val siteName: String? = null,
    val logoText: String? = null,
    val logoUrl: String? = null,
)
