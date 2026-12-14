package com.rojojun.blog.skill.presentation

import com.rojojun.blog.skill.application.SkillService
import com.rojojun.blog.skill.domain.SkillBook
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class SkillApi(private val service: SkillService) {
    @GetMapping("/api/v1/skills")
    fun publicSkills() = service.publicSkills()

    @GetMapping("/api/v1/admin/skills")
    fun adminSkills() = service.adminSkills()

    @PutMapping("/api/v1/admin/skills")
    fun replace(@RequestBody book: SkillBook) = service.replace(book)

    @ExceptionHandler(IllegalArgumentException::class)
    fun invalidSkill(error: IllegalArgumentException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.message ?: "기술 정보를 확인해 주세요.")
}
