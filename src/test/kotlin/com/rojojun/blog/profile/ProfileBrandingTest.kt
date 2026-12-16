package com.rojojun.blog.profile

import com.rojojun.blog.profile.application.ProfileService
import com.rojojun.blog.profile.persistence.ProfileJsonRepository
import com.rojojun.blog.profile.presentation.ProfileDto
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ProfileBrandingTest {
    @Test
    fun `기존 프로필과 홈 제목을 유지하면서 로고를 저장하고 제거한다`(@TempDir dir: Path) {
        val file = dir.resolve("profile.json")
        file.writeText("""{"name":"Jun","homeTitle":"Home","avatarUrl":"/portrait.png"}""")
        val service = ProfileService(ProfileJsonRepository(JsonMapper.builder().findAndAddModules().build(), file.toString()))
        service.updateProfile(ProfileDto.PatchRequest(siteName = "Blog", logoText = "J/", logoUrl = "/logo.png"))
        service.updateProfile(ProfileDto.PatchRequest(bio = "Developer"))
        val response = ProfileDto.Response.from(checkNotNull(service.getProfile()))
        assertEquals("Blog", response.siteName)
        assertEquals("Home", response.homeTitle)
        assertEquals("J/", response.logoText)
        assertEquals("/logo.png", response.logoUrl)
        assertEquals("/portrait.png", response.avatarUrl)
        assertFailsWith<IllegalArgumentException> { service.updateProfile(ProfileDto.PatchRequest(logoUrl = "//example.org")) }
        assertNull(service.updateProfile(ProfileDto.PatchRequest(logoUrl = "")).logoUrl)
    }
}
