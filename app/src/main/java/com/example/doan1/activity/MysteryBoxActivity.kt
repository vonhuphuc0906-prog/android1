package com.example.doan1.activity

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.doan1.R
import com.example.doan1.api.MysteryBoxRequest
import com.example.doan1.api.MysteryBoxResponse
import com.example.doan1.api.MysteryBoxStatusResponse
import com.example.doan1.api.RetrofitClient
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MysteryBoxActivity : AppCompatActivity() {

    private lateinit var ivMysteryBox: TextView
    private lateinit var tvSparkle: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var btnOpenBox: MaterialButton
    private lateinit var tvResult: TextView
    private lateinit var btnBackBox: MaterialButton

    private var currentUserId: Int = 1
    private var fromLogin: Boolean = false
    private var isOpening = false
    private var countDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mystery_box)

        currentUserId = intent.getIntExtra("USER_ID", intent.getIntExtra("userId", 1))
        fromLogin = intent.getBooleanExtra("FROM_LOGIN", false)

        ivMysteryBox = findViewById(R.id.ivMysteryBox)
        tvSparkle = findViewById(R.id.tvSparkle)
        tvCountdown = findViewById(R.id.tvCountdown)
        btnOpenBox = findViewById(R.id.btnOpenBox)
        tvResult = findViewById(R.id.tvResult)
        btnBackBox = findViewById(R.id.btnBackBox)

        startSparkleAnimation()

        btnOpenBox.setOnClickListener {
            if (!isOpening) openMysteryBox()
        }

        btnBackBox.setOnClickListener {
            goToMain()
        }

        // Kiểm tra trạng thái hộp quà khi mở màn hình
        checkStatus()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }

    private fun startSparkleAnimation() {
        val anim = ObjectAnimator.ofFloat(tvSparkle, "alpha", 0.3f, 1f, 0.3f).apply {
            duration = 1200
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
        }
        anim.start()
    }

    private fun shakeBox() {
        val shake = ObjectAnimator.ofFloat(ivMysteryBox, "rotation", 0f, 10f, -10f, 8f, -8f, 0f).apply {
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        val scale = ObjectAnimator.ofFloat(ivMysteryBox, "scaleX", 1f, 1.2f, 1f).apply {
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        val scaleY = ObjectAnimator.ofFloat(ivMysteryBox, "scaleY", 1f, 1.2f, 1f).apply {
            duration = 600
            interpolator = AccelerateDecelerateInterpolator()
        }
        shake.start()
        scale.start()
        scaleY.start()
    }

    private fun checkStatus() {
        RetrofitClient.instance.getMysteryBoxStatus(currentUserId).enqueue(object : Callback<MysteryBoxStatusResponse> {
            override fun onResponse(call: Call<MysteryBoxStatusResponse>, response: Response<MysteryBoxStatusResponse>) {
                val body = response.body()
                if (response.isSuccessful && body?.status == "success" && body.data != null) {
                    val status = body.data
                    if (status.canOpen) {
                        // Có thể mở ngay
                        enableOpenButton()
                    } else {
                        // Chưa đủ 24h -> disable + đếm ngược
                        disableOpenButton(status.nextAvailableInMs)
                    }
                }
            }

            override fun onFailure(call: Call<MysteryBoxStatusResponse>, t: Throwable) {
                Toast.makeText(this@MysteryBoxActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun enableOpenButton() {
        btnOpenBox.isEnabled = true
        btnOpenBox.text = "Mở hộp quà"
        btnOpenBox.alpha = 1f
        ivMysteryBox.text = "🎁"
        tvCountdown.visibility = View.GONE
        tvResult.visibility = View.GONE
        countDownTimer?.cancel()
    }

    private fun disableOpenButton(remainingMs: Long) {
        btnOpenBox.isEnabled = false
        btnOpenBox.text = "Chưa thể mở hộp quà"
        btnOpenBox.alpha = 0.5f
        ivMysteryBox.text = "🎁"
        tvResult.visibility = View.GONE
        tvCountdown.visibility = View.VISIBLE

        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(remainingMs, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSeconds = millisUntilFinished / 1000
                val hours = totalSeconds / 3600
                val minutes = (totalSeconds % 3600) / 60
                val seconds = totalSeconds % 60
                tvCountdown.text = String.format("⏳ Mở lại sau: %02d:%02d:%02d", hours, minutes, seconds)
            }

            override fun onFinish() {
                tvCountdown.visibility = View.GONE
                enableOpenButton()
            }
        }.start()
    }

    private fun openMysteryBox() {
        isOpening = true
        btnOpenBox.isEnabled = false
        btnOpenBox.text = "Đang mở quà..."
        tvResult.visibility = View.GONE

        shakeBox()

        val request = MysteryBoxRequest(userId = currentUserId)
        RetrofitClient.instance.openMysteryBox(request).enqueue(object : Callback<MysteryBoxResponse> {
            override fun onResponse(call: Call<MysteryBoxResponse>, response: Response<MysteryBoxResponse>) {
                isOpening = false
                val body = response.body()

                if (response.isSuccessful && body?.status == "success" && body.data != null) {
                    val reward = body.data
                    ivMysteryBox.text = "🎉"
                    tvResult.visibility = View.VISIBLE
                    tvResult.text = "🎉 ${reward.title}\n${reward.discountText}\nMã: ${reward.code}"
                    btnOpenBox.text = "Đã mở hôm nay"
                    btnOpenBox.isEnabled = false
                    btnOpenBox.alpha = 0.5f

                    tvResult.scaleX = 0.5f
                    tvResult.scaleY = 0.5f
                    tvResult.animate().scaleX(1f).scaleY(1f).setDuration(300).start()

                    Toast.makeText(
                        this@MysteryBoxActivity,
                        "Chúc mừng! Bạn nhận được voucher giảm ${reward.discountPercent}%",
                        Toast.LENGTH_LONG
                    ).show()

                    // Bắt đầu đếm ngược 24h
                    disableOpenButton(24 * 60 * 60 * 1000L)
                } else {
                    val message = body?.message ?: "Không thể mở hộp quà"
                    Toast.makeText(this@MysteryBoxActivity, message, Toast.LENGTH_LONG).show()
                    // Nếu server báo chưa đủ 24h -> check lại status
                    checkStatus()
                }
            }

            override fun onFailure(call: Call<MysteryBoxResponse>, t: Throwable) {
                isOpening = false
                Toast.makeText(this@MysteryBoxActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
                btnOpenBox.text = "Mở hộp quà"
                btnOpenBox.isEnabled = true
                btnOpenBox.alpha = 1f
            }
        })
    }

    private fun goToMain() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("USER_ID", currentUserId)
            putExtra("userId", currentUserId)
        }
        startActivity(intent)
        finish()
    }
}
