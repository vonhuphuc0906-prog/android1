package com.example.doan1.activity

import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.doan1.R
import com.example.doan1.api.ClaimVoucherRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.api.VoucherListResponse
import com.example.doan1.model.ApiResponse
import com.example.doan1.utils.DailyRewardManager
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

object DailyRewardDialog {

    fun show(
        context: Context,
        userId: Int,
        onPointsUpdated: () -> Unit
    ) {
        Log.d("DailyRewardDialog", "show with userId=$userId")

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_daily_reward, null)
        val tvStreak = view.findViewById<TextView>(R.id.tvRewardStreak)
        val progress = view.findViewById<ProgressBar>(R.id.progressRewardStreak)
        val btnClaim = view.findViewById<MaterialButton>(R.id.btnClaimDailyReward)
        val tvVoucherDesc = view.findViewById<TextView>(R.id.tvVoucherDesc)
        val btnVoucher = view.findViewById<MaterialButton>(R.id.btnClaimVoucher)
        val tvMyVouchers = view.findViewById<TextView>(R.id.tvMyVouchers)
        val btnMysteryBox = view.findViewById<MaterialButton>(R.id.btnMysteryBox)

        fun refreshServerVouchers() {
            RetrofitClient.instance.getUserVouchers(userId).enqueue(object : Callback<VoucherListResponse> {
                override fun onResponse(
                    call: Call<VoucherListResponse>,
                    response: Response<VoucherListResponse>
                ) {
                    val body = response.body()
                    Log.d("DailyRewardDialog", "refresh vouchers HTTP ${response.code()} body=$body")

                    if (response.isSuccessful && body?.status == "success") {
                        val list = body.data.orEmpty().filter { it.quantity > 0 }
                        if (list.isNotEmpty()) {
                            tvMyVouchers.visibility = View.VISIBLE
                            val summary = list.joinToString("  •  ") { "${it.voucherCode} x${it.quantity}" }
                            tvMyVouchers.text = context.getString(R.string.my_vouchers_summary, summary)
                        } else {
                            tvMyVouchers.visibility = View.GONE
                        }
                    }
                }

                override fun onFailure(call: Call<VoucherListResponse>, t: Throwable) {
                    Log.e("DailyRewardDialog", "refresh vouchers failed: ${t.message}", t)
                }
            })
        }

        fun claimVoucherOnServer(code: String, onDone: () -> Unit = {}) {
            val request = ClaimVoucherRequest(
                userId = userId,
                code = code,
                title = "Voucher điểm danh 7 ngày",
                discountText = "Giảm ${DailyRewardManager.percentOf(code)}% đơn hàng",
                discountPercent = DailyRewardManager.percentOf(code)
            )
            Log.d("DailyRewardDialog", "calling claimVoucher API: $request")

            RetrofitClient.instance.claimVoucher(request).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(
                    call: Call<ApiResponse>,
                    response: Response<ApiResponse>
                ) {
                    val resBody = response.body()
                    Log.d("DailyRewardDialog", "claimVoucher HTTP ${response.code()} body=$resBody")

                    if (response.isSuccessful && resBody?.status == "success") {
                        Toast.makeText(
                            context,
                            context.getString(
                                R.string.voucher_claimed_toast,
                                DailyRewardManager.percentOf(code)
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                        refreshServerVouchers()
                    } else {
                        Log.e("DailyRewardDialog", "claimVoucher failed: ${resBody?.message}")
                        Toast.makeText(
                            context,
                            resBody?.message ?: "Không lưu được voucher lên MySQL",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    onDone()
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Log.e("DailyRewardDialog", "claimVoucher onFailure: ${t.message}", t)
                    Toast.makeText(
                        context,
                        "Lỗi kết nối khi lưu voucher: ${t.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    onDone()
                }
            })
        }

        fun render() {
            val state = DailyRewardManager.getState(context, userId)
            tvStreak.text = context.getString(R.string.streak_status, state.streakDays)
            progress.max = 7
            progress.progress = state.streakDays.coerceIn(0, 7)

            if (state.checkedInToday) {
                btnClaim.isEnabled = false
                btnClaim.text = context.getString(R.string.checked_in_today, state.lastRewardPoints)
            } else {
                btnClaim.isEnabled = true
                val nextDay: Int = (state.streakDays % 7) + 1
                val pts: Int = DailyRewardManager.rewardForStreakDay(nextDay).first
                btnClaim.text = context.getString(R.string.check_in_day, nextDay, pts)
            }

            // Nút voucher chỉ để thông báo, KHÔNG bấm được
            btnVoucher.isEnabled = false
            if (state.voucherReady) {
                tvVoucherDesc.text = context.getString(R.string.voucher_ready_desc)
                btnVoucher.text = context.getString(
                    R.string.claim_voucher_percent,
                    DailyRewardManager.VOUCHER_PERCENT
                )
            } else {
                val left: Int = (7 - state.streakDays).coerceAtLeast(0)
                tvVoucherDesc.text = context.getString(R.string.voucher_not_ready_desc)
                btnVoucher.text = context.getString(R.string.voucher_days_left, left)
                Log.d("DailyRewardDialog", "voucher not ready: streak=${state.streakDays}, left=$left")
            }

            refreshServerVouchers()
        }

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setNegativeButton(context.getString(R.string.close_button), null)
            .create()

        // Bấm điểm danh -> tự động nhận voucher nếu đủ 7 ngày
        btnClaim.setOnClickListener {
            val outcome = DailyRewardManager.checkIn(context, userId)
            if (!outcome.alreadyCheckedIn) {
                val note = if (outcome.newStreakDays == 7) {
                    context.getString(R.string.reach_seven_days_note)
                } else {
                    ""
                }
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.check_in_success_toast,
                        outcome.newStreakDays,
                        outcome.pointsAwarded,
                        note
                    ),
                    Toast.LENGTH_LONG
                ).show()

                // Nếu đủ 7 ngày -> tự động claim voucher
                if (outcome.newStreakDays == 7 || outcome.voucherReady) {
                    val claimedCode = DailyRewardManager.claimVoucher(context, userId)
                    Log.d("DailyRewardDialog", "auto claim voucher -> $claimedCode")
                    if (claimedCode != null) {
                        claimVoucherOnServer(claimedCode) {
                            render()
                        }
                    }
                }

                onPointsUpdated()
                render()
            }
        }

        btnVoucher.setOnClickListener {
            // Không làm gì — nút đã bị disable
        }

        // Bấm mở hộp quà may mắn
        btnMysteryBox.setOnClickListener {
            Log.d("DailyRewardDialog", "btnMysteryBox clicked, userId=$userId")
            val intent = Intent(context, MysteryBoxActivity::class.java)
            intent.putExtra("USER_ID", userId)
            intent.putExtra("userId", userId)
            context.startActivity(intent)
            dialog.dismiss()
        }

        render()
        dialog.show()
    }
}
