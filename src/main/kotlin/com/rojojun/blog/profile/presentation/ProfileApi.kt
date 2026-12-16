package com.rojojun.blog.profile.presentation

import com.rojojun.blog.profile.application.ProfileService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/v1/profile")
class ProfileApi(private val profileService: ProfileService) {
    @GetMapping
    fun get(): ProfileDto.Response =
        profileService.getProfile()?.let { ProfileDto.Response.from(it) }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND)

    @PatchMapping
    fun update(@RequestBody request: ProfileDto.PatchRequest): ProfileDto.Response =
        ProfileDto.Response.from(profileService.updateProfile(request))
}
