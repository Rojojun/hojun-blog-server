package com.rojojun.blog.tag.presentation

import com.rojojun.blog.tag.persistence.TagPostCount

class TagDto {
    data class ListResponse(val tags: List<Response>)

    data class Response(val name: String, val postCount: Long) {
        companion object {
            fun from(tag: TagPostCount): Response = Response(tag.name, tag.postCount)
        }
    }
}
