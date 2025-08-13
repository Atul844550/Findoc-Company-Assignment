package com.example.assignment

data class PicsumPhoto(
    val id: Int,
    val author: String,
    val width: Int,
    val height: Int,
    val downloadUrl: String,
    val title: String = "Photo by ",
    val description: String = "Random image from Picsum"
)

