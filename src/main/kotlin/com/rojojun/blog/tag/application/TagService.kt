package com.rojojun.blog.tag.application

import com.rojojun.blog.post.domain.PostStatus
import com.rojojun.blog.tag.persistence.TagJpaRepository
import com.rojojun.blog.tag.persistence.TagPostCount
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TagService(private val tagRepository: TagJpaRepository) {
    @Transactional(readOnly = true)
    fun getPublishedTagCounts(): List<TagPostCount> = tagRepository.countByPostStatus(PostStatus.PUBLISHED)
}
