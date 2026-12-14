package com.rojojun.blog.skill.persistence

import com.rojojun.blog.skill.domain.SkillBook
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

@Repository
class SkillJsonRepository(
    private val mapper: JsonMapper,
    @Value("\${blog.skills.file}") filePath: String,
) {
    private val file = Path.of(filePath).toAbsolutePath().normalize()

    fun read(): SkillBook {
        val input = try {
            Files.newInputStream(file)
        } catch (_: NoSuchFileException) {
            ClassPathResource("default-skills.json").inputStream
        }
        return input.use { mapper.readValue(it, SkillBook::class.java) }
    }

    fun save(book: SkillBook) {
        Files.createDirectories(file.parent)
        val temporary = Files.createTempFile(file.parent, "skills-", ".tmp")
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), book)
            Files.move(temporary, file, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}
