package com.rojojun.blog.common

import jakarta.persistence.Column
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PrePersist
import jakarta.persistence.PreUpdate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@MappedSuperclass
abstract class BaseEntity {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0
        protected set

    @field:Column(nullable = false, updatable = false)
    lateinit var createdAt: ZonedDateTime
        protected set

    @field:Column(nullable = false)
    lateinit var updatedAt: ZonedDateTime
        protected set

    @field:Column
    var deletedAt: ZonedDateTime? = null
        protected set

    // 엔티티 유효성 검증, PrePersist & PreUpdate 시점 호출
    open fun guard() = Unit

    @PrePersist
    private fun prePersist() {
        guard()

        val now = now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    private fun preUpdate() {
        guard()

        updatedAt = now()
    }

    // DB가 보관하는 정밀도에 맞춰, 저장 직후와 다시 조회한 시각이 같게 한다.
    private fun now(): ZonedDateTime = ZonedDateTime.now().truncatedTo(ChronoUnit.MICROS)

    fun delete() {
        deletedAt ?: run { deletedAt = ZonedDateTime.now() }
    }

    fun restore() {
        deletedAt?.let { deletedAt = null }
    }
}
