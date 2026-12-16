package com.rojojun.blog.skill.domain

data class SkillBook(val skills: List<Skill>) {
    fun validate() {
        require(skills.distinctBy { it.id }.size == skills.size) { "기술 ID가 중복되었습니다." }
        require(skills.distinctBy { it.name.trim().lowercase() }.size == skills.size) { "기술명이 중복되었습니다." }
        skills.forEach { it.validate() }
    }
}

data class Skill(
    val id: String,
    val name: String,
    val group: String,
    val level: String,
    val focus: String,
    val visible: Boolean,
    val character: CharacterStyle,
    val stats: List<SkillStat>,
) {
    fun validate() {
        require(id.isNotBlank() && name.isNotBlank()) { "기술 ID와 이름이 필요합니다." }
        require(group.isNotBlank() && group.trim() != "전체") { "분야를 입력하세요. 전체는 필터 이름입니다." }
        require(level in setOf("주력", "활용", "관심")) { "숙련도를 선택하세요." }
        require(stats.all { it.label.isNotBlank() && it.value in 0..100 }) { "능력치 이름과 0~100 사이의 점수를 입력하세요." }
        require(stats.distinctBy { it.label.trim().lowercase() }.size == stats.size) { "능력치 이름이 중복되었습니다." }
        character.validate()
    }
}

data class SkillStat(val label: String, val value: Int)

data class CharacterStyle(val model: String, val color: String, val expression: String, val accessory: String) {
    fun validate() {
        require(color.matches(Regex("#[0-9a-fA-F]{6}"))) { "색상은 #RRGGBB 형식이어야 합니다." }
        require(model in setOf("rabbit", "bear", "dino", "penguin", "cat", "chick", "sprout", "monster", "dolphin", "elephant")) {
            "지원하지 않는 캐릭터입니다."
        }
        require(expression in setOf("smug", "curious", "joy", "wink", "calm", "dry", "fierce", "skeptical")) {
            "지원하지 않는 표정입니다."
        }
        require(accessory in setOf(
            "none", "initial", "coffee", "leaves", "cloud", "leaf", "wave", "headset", "sun",
            "star", "bracket", "trunk", "stack", "antenna", "terminal", "wings",
        )) { "지원하지 않는 장식입니다." }
    }
}
