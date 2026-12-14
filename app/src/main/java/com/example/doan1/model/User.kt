package com.example.doan1.model

import com.google.gson.annotations.SerializedName

data class User(
    val id: Int,
    @SerializedName("fullname") val fullName: String?,
    val email: String,
    val phone: String?,
    val address: String?,
    val birthday: String?,
    val balance: Double?
)

data class UserResponse(
    val status: String,
    val message: String?,
    val data: User?
)

data class ApiResponse(
    val status: String,
    val message: String,
    val user: User?,
    val userId: Int?
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class RegisterRequest(
    @SerializedName("fullname") val fullName: String,
    val email: String,
    val password: String
)
