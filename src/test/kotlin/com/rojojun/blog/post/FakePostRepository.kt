package com.rojojun.blog.post

import arrow.core.getOrElse
import com.rojojun.blog.post.domain.Post
import com.rojojun.blog.post.domain.PostContent
import com.rojojun.blog.post.domain.PostTitle
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable

fun testWritingPost(title: String = "제목", content: String = "내용"): Post.WritingPost = Post.WritingPost(
    title = PostTitle(title).getOrElse { error("검증을 통과해야 한다: $it") },
    content = PostContent(content).getOrElse { error("검증을 통과해야 한다: $it") },
)

class FakePostRepository(
    private val onSave: (Post.WritingPost) -> Post.IssuedPost = { error("save가 호출되면 안 된다") },
    private val onFindPost: (Int) -> Post.IssuedPost? = { error("findPost가 호출되면 안 된다") },
    private val onFindPosts: (Pageable) -> Page<Post.IssuedPost> = { error("findPosts가 호출되면 안 된다") },
) : PostRepository {
    override fun save(post: Post.WritingPost): Post.IssuedPost = onSave(post)
    override fun findPost(id: Int): Post.IssuedPost? = onFindPost(id)
    override fun findPosts(pageable: Pageable): Page<Post.IssuedPost> = onFindPosts(pageable)
}
