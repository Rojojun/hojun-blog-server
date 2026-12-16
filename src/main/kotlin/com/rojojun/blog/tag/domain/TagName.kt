package com.rojojun.blog.tag.domain

import java.text.Normalizer

class TagName private constructor(val value: String, val slug: String) {
    fun matches(storedName: String): Boolean = value.equals(storedName, ignoreCase = true)

    companion object {
        private const val MAX_SLUG_LENGTH = 255
        private val separator = Regex("""[^\p{L}\p{N}]+""")

        fun normalize(rawName: String): String =
            Normalizer.normalize(rawName.trim(), Normalizer.Form.NFC)

        fun from(rawName: String): TagName {
            val name = normalize(rawName)
            require(name.isNotBlank()) { "태그 이름은 비울 수 없습니다." }

            val slug = name.lowercase().replace(separator, "-").trim('-')
            require(slug.length in 1..MAX_SLUG_LENGTH) { "태그 이름으로 유효한 slug를 만들 수 없습니다." }
            return TagName(name, slug)
        }
    }
}
