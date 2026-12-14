package com.example.doan1.utils

import android.util.Patterns

object Validation {

    // Kiểm tra Email hợp lệ
    fun isValidEmail(email: String): Boolean {
        return email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    // Kiểm tra Mật khẩu (tối thiểu 6 ký tự)
    fun isValidPassword(password: String): Boolean {
        return password.isNotEmpty() && password.length >= 6
    }
}
