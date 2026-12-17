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
import com.example.doan1.model.User
import com.example.doan1.model.UserResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProfileActivity : AppCompatActivity() {

    private lateinit var edtFullname: EditText
    private lateinit var edtPhone: EditText
    private lateinit var edtAddress: EditText
    private lateinit var edtBirthday: EditText
    private lateinit var btnSaveProfile: Button
    private lateinit var btnLogout: Button
    private lateinit var btnBack: TextView

    private var currentUserId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        edtFullname = findViewById(R.id.edtFullname)
        edtPhone = findViewById(R.id.edtPhone)
        edtAddress = findViewById(R.id.edtAddress)
        edtBirthday = findViewById(R.id.edtBirthday)
        btnSaveProfile = findViewById(R.id.btnSaveProfile)
        btnLogout = findViewById(R.id.btnLogout)
        btnBack = findViewById(R.id.btnBack)

        currentUserId = intent.getIntExtra("USER_ID", -1)
        if (currentUserId == -1) {
            currentUserId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getInt("USER_ID", -1)
        }
        if (currentUserId == -1) {
            logout()
            return
        }

        loadUserProfile()

        btnBack.setOnClickListener { finish() }
        btnSaveProfile.setOnClickListener { updateProfile() }
        btnLogout.setOnClickListener { logout() }
    }

    private fun logout() {
        // Xóa lịch sử thông báo của user hiện tại trước khi đăng xuất
        if (currentUserId != -1) {
            NotificationHelper.clearHistory(this, currentUserId)
        }
        getSharedPreferences("UserPrefs", MODE_PRIVATE).edit().clear().apply()

        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun loadUserProfile() {
        RetrofitClient.instance.getUserProfile(currentUserId).enqueue(object : Callback<UserResponse> {
            override fun onResponse(call: Call<UserResponse>, response: Response<UserResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val user = response.body()?.data
                    user?.let {
                        edtFullname.setText(it.fullName ?: "")
                        edtPhone.setText(it.phone ?: "")
                        edtAddress.setText(it.address ?: "")
                        edtBirthday.setText(it.birthday ?: "")
                    }
                }
            }

            override fun onFailure(call: Call<UserResponse>, t: Throwable) {
                Toast.makeText(this@ProfileActivity, "Lỗi tải thông tin: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateProfile() {
        val updatedUser = User(
            id = currentUserId,
            fullName = edtFullname.text.toString().trim(),
            email = "",
            phone = edtPhone.text.toString().trim(),
            address = edtAddress.text.toString().trim(),
            birthday = edtBirthday.text.toString().trim(),
            balance = null
        )

        RetrofitClient.instance.updateUserProfile(updatedUser).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@ProfileActivity, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@ProfileActivity, "Cập nhật thất bại", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@ProfileActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
