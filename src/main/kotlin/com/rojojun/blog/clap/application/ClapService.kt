package com.rojojun.blog.clap.application

import com.rojojun.blog.clap.persistence.ClapRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ClapService(private val clapRepository: ClapRepository) {
    @Transactional
    fun addClaps(postId: Long, visitorId: UUID, count: Int): Long? {
        require(count in 1..MAX_CLAPS_PER_POST)
        if (!clapRepository.lockVisiblePost(postId)) return null

        clapRepository.add(postId, visitorId, count, MAX_CLAPS_PER_POST)
        return clapRepository.totalsByPostIds(listOf(postId))[postId] ?: 0L
    }

    companion object {
        const val MAX_CLAPS_PER_POST = 50
    }
}
