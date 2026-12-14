package com.example.doan1.model

data class FoodResponse(
    val status: String,
    val message: String?,
    val data: List<Food>?
)
