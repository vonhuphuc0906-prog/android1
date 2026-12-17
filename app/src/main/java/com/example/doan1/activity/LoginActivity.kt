package com.example.doan1.activity

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.doan1.R
import com.example.doan1.api.RetrofitClient
import com.example.doan1.model.ApiResponse
import com.example.doan1.model.LoginRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var edtEmail: EditText
    private lateinit var edtPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var txtRegister: TextView
    private lateinit var txtForgot: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Ánh xạ các View từ giao diện XML
        edtEmail = findViewById(R.id.edtEmail)
        edtPassword = findViewById(R.id.edtPassword)
        btnLogin = findViewById(R.id.btnLogin)
        txtRegister = findViewById(R.id.txtRegister)
        txtForgot = findViewById(R.id.txtForgot)

        // Đăng nhập
        btnLogin.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            val password = edtPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ email và mật khẩu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            performLogin(email, password)
        }

        // Chuyển sang màn hình Đăng ký
        txtRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Quên mật khẩu: điền sẵn email nếu đã gõ
        txtForgot.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java).apply {
                putExtra("EMAIL", edtEmail.text.toString().trim())
            }
            startActivity(intent)
        }
    }

    private fun performLogin(email: String, pass: String) {
        val request = LoginRequest(email, pass)

        RetrofitClient.instance.login(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success") {
                        val user = apiResponse.user

                        if (user == null) {
                            Toast.makeText(
                                this@LoginActivity,
                                "Không nhận được thông tin tài khoản từ server",
                                Toast.LENGTH_SHORT
                            ).show()
                            return
                        }

                        // Lưu id user đang đăng nhập
                        getSharedPreferences("UserPrefs", MODE_PRIVATE).edit()
                            .putInt("USER_ID", user.id)
                            .apply()

                        Toast.makeText(
                            this@LoginActivity,
                            "Đăng nhập thành công! Chào ${user.fullName ?: user.email}",
                            Toast.LENGTH_SHORT
                        ).show()

                        // Mở hộp quà trước khi vào MainActivity
                        val intent = Intent(this@LoginActivity, MysteryBoxActivity::class.java).apply {
                            putExtra("USER_ID", user.id)
                            putExtra("userId", user.id)
                            putExtra("FROM_LOGIN", true)
                        }
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            apiResponse?.message ?: "Đăng nhập thất bại",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else if (response.code() == 403) {
                    // Tài khoản chưa xác thực email -> mở màn nhập mã
                    Toast.makeText(this@LoginActivity, "Tài khoản chưa xác thực email!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this@LoginActivity, VerifyOtpActivity::class.java).apply {
                        putExtra("EMAIL", email)
                    }
                    startActivity(intent)
                } else {
                    Toast.makeText(this@LoginActivity, "Sai email hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@LoginActivity, "Lỗi kết nối Server: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
