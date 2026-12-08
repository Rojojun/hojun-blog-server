package com.rojojun.blog.user

import com.rojojun.blog.common.DataEntity

sealed interface User: DataEntity {
    data class AuthorUser(
        val id: Long,
        val email: String,
        val name: String,
        val password: String,
    )

    data class ReaderUser(
        val id: Long,
        val name: String,
        val password: String,
    )
}
