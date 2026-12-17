package com.example.doan1.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.doan1.R
import com.example.doan1.api.ForgotPasswordRequest
import com.example.doan1.api.ResetPasswordRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.model.ApiResponse
import com.google.android.material.button.MaterialButton
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var layoutStep1: View
    private lateinit var layoutStep2: View
    private lateinit var edtEmail: EditText
    private lateinit var tvInfo: TextView
    private var email: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        layoutStep1 = findViewById(R.id.layoutStep1)
        layoutStep2 = findViewById(R.id.layoutStep2)
        edtEmail = findViewById(R.id.edtForgotEmail)
        tvInfo = findViewById(R.id.tvForgotInfo)

        val btnSend = findViewById<MaterialButton>(R.id.btnSendCode)
        val btnReset = findViewById<MaterialButton>(R.id.btnResetPassword)
        val edtOtp = findViewById<EditText>(R.id.edtResetOtp)
        val edtNew = findViewById<EditText>(R.id.edtNewPassword)
        val edtConfirm = findViewById<EditText>(R.id.edtConfirmPassword)

        // Điền sẵn email nếu màn đăng nhập đã gõ
        edtEmail.setText(intent.getStringExtra("EMAIL").orEmpty())

        findViewById<TextView>(R.id.tvBackToLogin).setOnClickListener { finish() }

        btnSend.setOnClickListener {
            val input = edtEmail.text.toString().trim()
            if (input.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendCode(input, btnSend)
        }

        findViewById<TextView>(R.id.tvResendReset).setOnClickListener {
            sendCode(email, null)
        }

        btnReset.setOnClickListener {
            val otp = edtOtp.text.toString().trim()
            val newPass = edtNew.text.toString()
            val confirm = edtConfirm.text.toString()

            when {
                otp.length != 6 ->
                    Toast.makeText(this, "Vui lòng nhập đủ 6 số", Toast.LENGTH_SHORT).show()
                newPass.length < 6 ->
                    Toast.makeText(this, "Mật khẩu tối thiểu 6 ký tự", Toast.LENGTH_SHORT).show()
                newPass != confirm ->
                    Toast.makeText(this, "Mật khẩu nhập lại không khớp", Toast.LENGTH_SHORT).show()
                else -> resetPassword(otp, newPass, btnReset)
            }
        }
    }

    // Đọc message lỗi từ server (400, 404...)
    private fun errorMessage(response: Response<*>, default: String): String {
        return try {
            val body = response.errorBody()?.string().orEmpty()
            JSONObject(body).optString("message", default)
        } catch (e: Exception) {
            default
        }
    }

    private fun sendCode(targetEmail: String, btn: MaterialButton?) {
        btn?.isEnabled = false
        RetrofitClient.instance.forgotPassword(ForgotPasswordRequest(targetEmail))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    btn?.isEnabled = true
                    if (response.isSuccessful && response.body()?.status == "success") {
                        email = targetEmail
                        tvInfo.text = "Mã 6 số đã được gửi tới\n$email"
                        layoutStep1.visibility = View.GONE
                        layoutStep2.visibility = View.VISIBLE
                        Toast.makeText(this@ForgotPasswordActivity, "Đã gửi mã, kiểm tra email", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            this@ForgotPasswordActivity,
                            errorMessage(response, "Không gửi được mã"),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    btn?.isEnabled = true
                    Toast.makeText(this@ForgotPasswordActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    private fun resetPassword(otp: String, newPass: String, btn: MaterialButton) {
        btn.isEnabled = false
        RetrofitClient.instance.resetPassword(ResetPasswordRequest(email, otp, newPass))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    btn.isEnabled = true
                    if (response.isSuccessful && response.body()?.status == "success") {
                        Toast.makeText(
                            this@ForgotPasswordActivity,
                            "Đổi mật khẩu thành công! Hãy đăng nhập.",
                            Toast.LENGTH_LONG
                        ).show()
                        val intent = Intent(this@ForgotPasswordActivity, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                    } else {
                        Toast.makeText(
                            this@ForgotPasswordActivity,
                            errorMessage(response, "Không đổi được mật khẩu"),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    btn.isEnabled = true
                    Toast.makeText(this@ForgotPasswordActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
    }
}
