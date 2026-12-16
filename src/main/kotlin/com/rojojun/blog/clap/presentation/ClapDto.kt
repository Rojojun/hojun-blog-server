package com.rojojun.blog.clap.presentation

class ClapDto {
    data class Request(val count: Int)
    data class Response(val postId: Long, val totalClaps: Long)
}
