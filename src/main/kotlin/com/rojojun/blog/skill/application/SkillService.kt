package com.rojojun.blog.skill.application

import com.rojojun.blog.skill.domain.SkillBook
import com.rojojun.blog.skill.persistence.SkillJsonRepository
import org.springframework.stereotype.Service

@Service
class SkillService(private val repository: SkillJsonRepository) {
    fun publicSkills() = SkillBook(repository.read().skills.filter { it.visible })

    fun adminSkills() = repository.read()

    fun replace(book: SkillBook): SkillBook {
        book.validate()
        repository.save(book)
        return book
    }
}
