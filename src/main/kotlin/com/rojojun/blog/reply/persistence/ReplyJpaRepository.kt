package com.rojojun.blog.reply.persistence

import com.rojojun.blog.reply.domain.ReplyModel
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ReplyJpaRepository : JpaRepository<ReplyModel, Long> {
    fun findByIdAndDeletedAtIsNull(id: Long): ReplyModel?

    fun findAllByPostIdAndDeletedAtIsNull(
        postId: Long,
        pageable: Pageable,
    ): Page<ReplyModel>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReplyModel r where r.id = :id and r.deletedAt is null")
    fun findActiveForUpdate(@Param("id") id: Long): ReplyModel?

    @Query(
        """
        select r.postId as postId, count(r.id) as responseCount
        from ReplyModel r
        where r.postId in :postIds and r.deletedAt is null
        group by r.postId
        """,
    )
    fun countActiveByPostIds(@Param("postIds") postIds: Collection<Long>): List<PostResponseCount>
}

interface PostResponseCount {
    val postId: Long
    val responseCount: Long
}
