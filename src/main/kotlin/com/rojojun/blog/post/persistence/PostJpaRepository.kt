package com.rojojun.blog.post.persistence

import com.rojojun.blog.post.domain.PostModel
import com.rojojun.blog.post.domain.PostStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.ZonedDateTime

interface PostJpaRepository : JpaRepository<PostModel, Long> {
    fun findByIdAndDeletedAtIsNull(id: Long): PostModel?
    fun existsByIdAndStatusInAndDeletedAtIsNull(id: Long, statuses: Collection<PostStatus>): Boolean
    fun findAllByDeletedAtIsNull(pageable: Pageable): Page<PostModel>
    fun findAllByStatusAndDeletedAtIsNull(status: PostStatus, pageable: Pageable): Page<PostModel>

    // 조회수만 갱신해 글 수정 시각은 유지한다.
    @Query(
        value = """
            UPDATE posts SET read_count = read_count + 1
            WHERE slug = :slug AND status IN ('PUBLISHED', 'UNLISTED') AND deleted_at IS NULL
            RETURNING *
        """,
        nativeQuery = true,
    )
    fun incrementReadCountAndGet(@Param("slug") slug: String): PostModel?

    @Query(
        value = """
            select distinct cast(extract(year from published_at at time zone 'Asia/Seoul') as integer)
            from posts where status = 'PUBLISHED' and deleted_at is null
            order by 1 desc
        """,
        nativeQuery = true,
    )
    fun publishedYears(): List<Int>

    @Query(
        """
        select p from PostModel p
        where p.status = :status and p.deletedAt is null
          and (:filterYear = false or (p.publishedAt >= :fromDate and p.publishedAt < :untilDate))
          and (
            :query = ''
            or locate(lower(:query), lower(p.title)) > 0
            or locate(lower(:query), lower(coalesce(p.subtitle, ''))) > 0
            or locate(lower(:query), lower(p.content)) > 0
          )
          and (
            :tag = ''
            or exists (
                select 1 from PostModel tagged join tagged.assignedTags t
                where tagged.id = p.id and (t.slug = lower(:tag) or lower(t.name) = lower(:tag))
            )
          )
        """
    )
    fun searchByStatus(
        @Param("status") status: PostStatus,
        @Param("query") query: String,
        @Param("tag") tag: String,
        @Param("filterYear") filterYear: Boolean,
        @Param("fromDate") fromDate: ZonedDateTime?,
        @Param("untilDate") untilDate: ZonedDateTime?,
        pageable: Pageable,
    ): Page<PostModel>
}
