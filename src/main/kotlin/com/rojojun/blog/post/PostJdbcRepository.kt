package com.rojojun.blog.post

import org.springframework.data.repository.CrudRepository
import org.springframework.data.repository.PagingAndSortingRepository

interface PostJdbcRepository : CrudRepository<PostEntity, Int>, PagingAndSortingRepository<PostEntity, Int>
