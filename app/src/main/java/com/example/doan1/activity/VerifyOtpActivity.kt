package com.example.doan1.activity

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.doan1.R
import com.example.doan1.api.ResendOtpRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.api.VerifyOtpRequest
import com.example.doan1.model.ApiResponse
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class VerifyOtpActivity : AppCompatActivity() {

    private lateinit var email: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_otp)

        email = intent.getStringExtra("EMAIL").orEmpty()
        if (email.isEmpty()) {
            finish()
            return
        }

        findViewById<TextView>(R.id.tvOtpInfo).text = "Mã 6 số đã được gửi tới\n$email"

        val edtOtp = findViewById<EditText>(R.id.edtOtp)
        val btnVerify = findViewById<MaterialButton>(R.id.btnVerify)
        val tvResend = findViewById<TextView>(R.id.tvResend)

        btnVerify.setOnClickListener {
            val otp = edtOtp.text.toString().trim()
            if (otp.length != 6) {
                Toast.makeText(this, "Vui lòng nhập đủ 6 số", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnVerify.isEnabled = false
            verify(otp, btnVerify)
        }

        tvResend.setOnClickListener { resend() }
    }

    private fun verify(otp: String, btn: MaterialButton) {
        RetrofitClient.instance.verifyOtp(VerifyOtpRequest(email, otp))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    btn.isEnabled = true
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(
                            this@VerifyOtpActivity,
                            "Xác thực thành công! Hãy đăng nhập.",
                            Toast.LENGTH_LONG
                        ).show()
                        // Về màn đăng nhập, xóa các màn trước đó
                        val intent = Intent(this@VerifyOtpActivity, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                    } else {
                        Toast.makeText(
                            this@VerifyOtpActivity,
                            "Mã sai hoặc đã hết hạn!",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    btn.isEnabled = true
                    Toast.makeText(this@VerifyOtpActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    private fun resend() {
        RetrofitClient.instance.resendOtp(ResendOtpRequest(email))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    val msg = if (response.isSuccessful) "Đã gửi lại mã, kiểm tra email" else "Không gửi lại được mã"
                    Toast.makeText(this@VerifyOtpActivity, msg, Toast.LENGTH_SHORT).show()
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Toast.makeText(this@VerifyOtpActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
    }
}
