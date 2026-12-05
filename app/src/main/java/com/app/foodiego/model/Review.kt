package com.app.foodiego.model

data class Comment(val id: String, val author: String, val userId: String, val text: String)
data class Review(val restaurantId: String, val author: String, val userId: String, val score: Int, val text: String,
    val comments: List<Comment> = emptyList(), val id: String, val restaurantName: String = "", val visible: Boolean = true,
    val createdAt: String? = null, val photoUrl: String? = null, val hasPhoto: Boolean = false)
