package com.rojojun.blog.clap.persistence

import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
class ClapRepository(private val jdbcClient: JdbcClient) {
    fun lockVisiblePost(postId: Long): Boolean =
        jdbcClient.sql(
            """
            SELECT id
            FROM posts
            WHERE id = :postId
              AND deleted_at IS NULL
              AND status IN ('PUBLISHED', 'UNLISTED')
            FOR NO KEY UPDATE
            """,
        ).param("postId", postId)
            .query(Long::class.javaObjectType)
            .optional()
            .isPresent

    fun add(postId: Long, visitorId: UUID, count: Int, limit: Int) {
        jdbcClient.sql(
            """
            INSERT INTO post_claps (post_id, visitor_id, clap_count)
            VALUES (:postId, :visitorId, :count)
            ON CONFLICT (post_id, visitor_id) DO UPDATE
            SET clap_count = LEAST(:limit, post_claps.clap_count + EXCLUDED.clap_count)
            WHERE post_claps.clap_count < :limit
            """,
        ).param("postId", postId)
            .param("visitorId", visitorId)
            .param("count", count)
            .param("limit", limit)
            .update()
    }

    fun totalsByPostIds(postIds: Collection<Long>): Map<Long, Long> {
        if (postIds.isEmpty()) return emptyMap()

        return jdbcClient.sql(
            """
            SELECT post_id, SUM(clap_count) AS total_claps
            FROM post_claps
            WHERE post_id IN (:postIds)
            GROUP BY post_id
            """,
        ).param("postIds", postIds)
            .query { row, _ -> row.getLong("post_id") to row.getLong("total_claps") }
            .list()
            .toMap()
    }
}
