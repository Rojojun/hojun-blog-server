package com.rojojun.blog.post.persistence

import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface PostJpaRepository : JpaRepository<PostModel, Long> {
    fun findByIdAndDeletedAtIsNull(id: Long): PostModel?
    fun findAllByStatusAndDeletedAtIsNull(status: PostStatus, pageable: Pageable): Page<PostModel>
}
