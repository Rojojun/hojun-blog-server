package com.rojojun.blog.tag.persistence

import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.tag.domain.TagModel
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface TagJpaRepository : JpaRepository<TagModel, Long> {
    fun findBySlug(slug: String): TagModel?

    @Modifying
    @Query(
        value = """
            INSERT INTO tags (name, slug)
            VALUES (:name, :slug)
            ON CONFLICT (slug) DO NOTHING
        """,
        nativeQuery = true,
    )
    fun insertIfAbsent(@Param("name") name: String, @Param("slug") slug: String): Int

    @Query(
        """
        select p.id as postId, tag.name as name
        from PostModel p join p.assignedTags tag
        where p.id in :postIds
        order by tag.name, tag.id
        """,
    )
    fun findNamesByPostIds(@Param("postIds") postIds: Collection<Long>): List<PostTagName>

    @Query(
        """
        select tag.name as name, count(p.id) as postCount
        from PostModel p join p.assignedTags tag
        where p.status = :status and p.deletedAt is null
        group by tag.id, tag.name
        order by count(p.id) desc, tag.name
        """,
    )
    fun countByPostStatus(@Param("status") status: PostStatus): List<TagPostCount>
}

interface PostTagName {
    val postId: Long
    val name: String
}

interface TagPostCount {
    val name: String
    val postCount: Long
}
