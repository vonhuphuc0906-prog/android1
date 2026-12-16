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
import com.example.doan1.model.RegisterRequest
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {

    private lateinit var edtFullName: EditText
    private lateinit var edtEmail: EditText
    private lateinit var edtPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var txtLoginRedirect: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Ánh xạ các View
        edtFullName = findViewById(R.id.edtFullName)
        edtEmail = findViewById(R.id.edtEmail)
        edtPassword = findViewById(R.id.edtPassword)
        btnRegister = findViewById(R.id.btnRegister)
        txtLoginRedirect = findViewById(R.id.txtLoginRedirect)

        btnRegister.setOnClickListener {
            val fullName = edtFullName.text.toString().trim()
            val email = edtEmail.text.toString().trim()
            val password = edtPassword.text.toString().trim()

            if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            performRegister(fullName, email, password)
        }

        // Quay lại màn hình đăng nhập
        txtLoginRedirect.setOnClickListener {
            finish()
        }
    }

    private fun performRegister(fullName: String, email: String, password: String) {
        // Truyền đúng tên biến 'password' khớp với model RegisterRequest
        val request = RegisterRequest(fullName, email, password)

        RetrofitClient.instance.register(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    val res = response.body()
                    if (res?.status == "success") {
                        Toast.makeText(this@RegisterActivity, "Đã gửi mã xác thực về email!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@RegisterActivity, VerifyOtpActivity::class.java).apply {
                            putExtra("EMAIL", email)
                        }
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(this@RegisterActivity, res?.message ?: "Đăng ký thất bại", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    try {
                        val errorMsg = response.errorBody()?.string() ?: "Lỗi server"
                        Toast.makeText(this@RegisterActivity, "Lỗi: $errorMsg", Toast.LENGTH_LONG).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@RegisterActivity, "Email này đã được sử dụng hoặc lỗi server!", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@RegisterActivity, "Lỗi kết nối Server: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
