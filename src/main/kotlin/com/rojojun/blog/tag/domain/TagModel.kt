package com.rojojun.blog.tag.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "tags")
class TagModel(name: String, slug: String) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    @field:Column(columnDefinition = "text", nullable = false)
    var name: String = name
        protected set

    @field:Column(length = 255, nullable = false, unique = true)
    var slug: String = slug
        protected set
}
