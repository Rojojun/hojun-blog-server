package com.rojojun.blog.post.persistence

import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface PostJpaRepository : JpaRepository<PostModel, Long> {
    fun findByIdAndDeletedAtIsNull(id: Long): PostModel?
    fun findAllByDeletedAtIsNull(pageable: Pageable): Page<PostModel>
    fun findAllByStatusAndDeletedAtIsNull(status: PostStatus, pageable: Pageable): Page<PostModel>

    fun findBySlugAndStatusInAndDeletedAtIsNull(slug: String, statuses: Collection<PostStatus>): PostModel?

    @Query(
        """
        select p from PostModel p
        where p.status = :status and p.deletedAt is null
          and (
            locate(lower(:query), lower(p.title)) > 0
            or locate(lower(:query), lower(coalesce(p.subtitle, ''))) > 0
            or locate(lower(:query), lower(p.content)) > 0
          )
        """
    )
    fun searchByStatus(
        @Param("status") status: PostStatus,
        @Param("query") query: String,
        pageable: Pageable,
    ): Page<PostModel>
}
