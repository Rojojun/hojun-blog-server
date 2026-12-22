package com.rojojun.blog.post.domain

import com.rojojun.blog.common.BaseEntity
import com.rojojun.blog.tag.domain.TagModel
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.ManyToMany
import jakarta.persistence.Table
import java.time.ZonedDateTime
import java.util.UUID

@Entity
@Table(name = "posts")
class PostModel(
    status: PostStatus = PostStatus.DRAFT,
    readCount: Int,
    title: String,
    subtitle: String? = null,
    content: String,
    contentFormat: String,
    coverImageUrl: String? = null,
    slug: String? = null,
    publishedAt: ZonedDateTime? = null,
) : BaseEntity() {
    @field:Enumerated(EnumType.STRING)
    @field:Column(length = 16, nullable = false)
    var status: PostStatus = status
        protected set

    var readCount: Int = readCount
        protected set

    @field:Column(columnDefinition = "text", nullable = false)
    var title: String = title
        protected set

    @field:Column(columnDefinition = "text")
    var subtitle: String? = subtitle
        protected set

    @field:Column(columnDefinition = "text", nullable = false)
    var content: String = content
        protected set

    @field:Column(length = 32, nullable = false)
    var contentFormat: String = contentFormat
        protected set

    @field:Column(columnDefinition = "text")
    var coverImageUrl: String? = coverImageUrl
        protected set

    @field:Column(length = 255, unique = true)
    var slug: String? = slug
        protected set

    var publishedAt: ZonedDateTime? = publishedAt
        protected set

    @field:ManyToMany
    @field:JoinTable(
        name = "post_tags",
        joinColumns = [JoinColumn(name = "post_id")],
        inverseJoinColumns = [JoinColumn(name = "tag_id")],
    )
    private var assignedTags: MutableSet<TagModel> = linkedSetOf()

    fun replaceTags(tags: Set<TagModel>) {
        assignedTags.retainAll(tags)
        assignedTags.addAll(tags)
    }

    fun publish(visibility: PostStatus, requestedSlug: String?, now: ZonedDateTime) {
        require(status == PostStatus.DRAFT && deletedAt == null) { "발행할 수 없는 글입니다." }
        require(visibility != PostStatus.DRAFT) { "발행 공개 범위를 선택해야 합니다." }
        validateContent(title, content)

        val publicationSlug = requestedSlug ?: title.lowercase()
            .replace(Regex("""[^\p{L}\p{N}]+"""), "-")
            .trim('-')
            .take(255)
            .trimEnd { it == '-' || Character.isHighSurrogate(it) }
            .ifEmpty { if (id > 0) "post-$id" else "post-${UUID.randomUUID()}" }
        require(Slug(publicationSlug).isRight()) { "slug가 유효하지 않습니다." }

        status = visibility
        slug = publicationSlug
        publishedAt = now
    }

    /** 초안은 아직 쓰는 중이므로 제목·본문 검증을 발행할 때로 미룬다. */
    fun updateDraft(title: String, subtitle: String?, content: String, coverImageUrl: String?) {
        require(status == PostStatus.DRAFT) { "이미 발행된 글은 임시저장할 수 없습니다." }
        replaceContent(title, subtitle, content, coverImageUrl)
    }

    fun update(title: String, subtitle: String?, content: String, coverImageUrl: String?) {
        validateContent(title, content)
        replaceContent(title, subtitle, content, coverImageUrl)
    }

    private fun replaceContent(title: String, subtitle: String?, content: String, coverImageUrl: String?) {
        this.title = title
        this.subtitle = subtitle
        this.content = content
        this.coverImageUrl = coverImageUrl
    }

    private fun validateContent(title: String, content: String) {
        require(PostTitle(title).isRight()) { "제목이 유효하지 않습니다." }
        require(PostContent(content).isRight()) { "본문이 유효하지 않습니다." }
    }
}

enum class PostStatus {
    DRAFT,
    PUBLISHED,
    UNLISTED,
}
