package com.rojojun.blog.tag.presentation

import com.rojojun.blog.tag.application.TagService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

@RestController
class TagApi(private val tagService: TagService) {
    @GetMapping("/api/v1/tags")
    fun list(): TagDto.ListResponse =
        TagDto.ListResponse(tagService.getPublishedTagCounts().map { TagDto.Response.from(it) })
}
