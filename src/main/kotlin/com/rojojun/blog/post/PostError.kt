package com.rojojun.blog.post

sealed interface PostError {
    data object BlankTitle : PostError
    data class TitleTooLong(val max: Int) : PostError
    data object BlankContent : PostError
    data class ContentTooLong(val max: Int) : PostError
    data object PostNotFound : PostError
    data object InvalidStoredPost: PostError
}
