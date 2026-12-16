package com.rojojun.blog.profile.persistence

import com.rojojun.blog.profile.domain.Profile
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Repository
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

@Repository
class ProfileJsonRepository(
    private val jsonMapper: JsonMapper,
    @Value("\${blog.profile.file}") filePath: String,
) {
    private val file = Path.of(filePath).toAbsolutePath().normalize()

    fun find(): Profile? = try {
        Files.newInputStream(file).use { jsonMapper.readValue(it, Profile::class.java) }
    } catch (_: NoSuchFileException) {
        null
    }

    fun save(profile: Profile): Profile {
        Files.createDirectories(file.parent)
        val temporary = Files.createTempFile(file.parent, "profile-", ".tmp")
        try {
            jsonMapper.writeValue(temporary.toFile(), profile)
            Files.move(temporary, file, ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
        return profile
    }
}
