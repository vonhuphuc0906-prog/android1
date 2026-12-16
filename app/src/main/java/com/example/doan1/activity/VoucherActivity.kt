package com.example.doan1.activity

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doan1.R
import com.example.doan1.api.RetrofitClient
import com.example.doan1.api.VoucherDto
import com.example.doan1.api.VoucherListResponse
import com.example.doan1.utils.DailyRewardManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

data class VoucherItem(
    val code: String,
    val title: String,
    val discountText: String,
    val quantity: Int
)

class VoucherActivity : AppCompatActivity() {

    private lateinit var tvVoucherInfo: TextView
    private lateinit var tvSelectedVoucher: TextView
    private lateinit var rvVouchers: RecyclerView
    private lateinit var btnApplyVoucher: Button
    private lateinit var tvClearVoucher: TextView

    private var selectedVoucher: VoucherItem? = null
    private var currentUserId: Int = 1
    private var voucherAdapter: VoucherAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voucher)

        tvVoucherInfo = findViewById(R.id.tvVoucherInfo)
        tvSelectedVoucher = findViewById(R.id.tvSelectedVoucher)
        rvVouchers = findViewById(R.id.rvVouchers)
        btnApplyVoucher = findViewById(R.id.btnApplyVoucher)
        tvClearVoucher = findViewById(R.id.tvClearVoucher)

        currentUserId = intent.getIntExtra(
            "userId",
            intent.getIntExtra(
                "USER_ID",
                intent.getIntExtra(
                    "user_id",
                    intent.getIntExtra("id", 1)
                )
            )
        )
        Log.d("VoucherActivity", "currentUserId = $currentUserId")

        rvVouchers.layoutManager = LinearLayoutManager(this)

        tvClearVoucher.setOnClickListener {
            selectedVoucher = null
            tvSelectedVoucher.text = getString(R.string.no_voucher_selected)
            voucherAdapter?.clearSelection()
        }

        btnApplyVoucher.setOnClickListener {
            val chosen = selectedVoucher
            if (chosen == null) {
                Toast.makeText(
                    this,
                    getString(R.string.select_voucher_first),
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val data = Intent().apply {
                putExtra("voucher_code", chosen.code)
                putExtra("voucher_discount", chosen.discountText)
                putExtra("voucher_quantity", chosen.quantity)
            }
            setResult(Activity.RESULT_OK, data)
            Toast.makeText(
                this,
                getString(R.string.applied_voucher_toast, chosen.code),
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }

        loadDailyVouchersFromMySql(currentUserId)
    }

    override fun onResume() {
        super.onResume()
        loadDailyVouchersFromMySql(currentUserId)
    }

    private fun loadDailyVouchersFromMySql(userId: Int) {
        Log.d("VoucherActivity", "loadDailyVouchersFromMySql userId=$userId")
        RetrofitClient.instance.getUserVouchers(userId).enqueue(object : Callback<VoucherListResponse> {
            override fun onResponse(
                call: Call<VoucherListResponse>,
                response: Response<VoucherListResponse>
            ) {
                val body = response.body()
                Log.d("VoucherActivity", "HTTP ${response.code()} body=$body")

                if (response.isSuccessful && body?.status == "success") {
                    val all: List<VoucherDto> = body.data.orEmpty()
                    Log.d("VoucherActivity", "all vouchers from server: $all")

                    // Lấy TẤT CẢ voucher còn quantity > 0 (GIAM10 + GIAM35 + ...)
                    val vouchers: List<VoucherItem> = all
                        .filter { dto -> dto.quantity > 0 }
                        .map { dto ->
                            VoucherItem(
                                code = dto.voucherCode,
                                title = dto.title,
                                discountText = dto.discountText,
                                quantity = dto.quantity
                            )
                        }
                    Log.d("VoucherActivity", "filtered vouchers: $vouchers")

                    if (vouchers.isEmpty()) {
                        tvVoucherInfo.text = "Chưa có voucher nào. Điểm danh đủ 7 ngày để nhận thêm!"
                    } else {
                        val totalQty = vouchers.sumOf { it.quantity }
                        tvVoucherInfo.text = "Bạn có $totalQty mã voucher"
                    }
                    bindVouchers(vouchers)
                } else {
                    Log.e("VoucherActivity", "Load voucher failed: ${body?.message}")
                    tvVoucherInfo.text = "Không tải được voucher"
                    bindVouchers(emptyList())
                }
            }

            override fun onFailure(call: Call<VoucherListResponse>, t: Throwable) {
                Log.e("VoucherActivity", "onFailure: ${t.message}", t)
                tvVoucherInfo.text = "Lỗi kết nối máy chủ"
                Toast.makeText(
                    this@VoucherActivity,
                    "Lỗi kết nối máy chủ: ${t.message}",
                    Toast.LENGTH_LONG
                ).show()
                bindVouchers(emptyList())
            }
        })
    }

    private fun bindVouchers(vouchers: List<VoucherItem>) {
        val stillExists = selectedVoucher?.let { sel ->
            vouchers.any { it.code == sel.code }
        } ?: false
        if (!stillExists) {
            selectedVoucher = null
            tvSelectedVoucher.text = getString(R.string.no_voucher_selected)
        }

        val adapter = VoucherAdapter(vouchers) { item ->
            selectedVoucher = item
            tvSelectedVoucher.text = getString(
                R.string.selected_voucher_label,
                item.code,
                item.discountText
            )
        }
        voucherAdapter = adapter
        rvVouchers.adapter = adapter
    }

    private class VoucherAdapter(
        private val items: List<VoucherItem>,
        private val onClick: (VoucherItem) -> Unit
    ) : RecyclerView.Adapter<VoucherAdapter.VoucherViewHolder>() {

        private var selectedPosition = RecyclerView.NO_POSITION

        fun clearSelection() {
            val prev = selectedPosition
            selectedPosition = RecyclerView.NO_POSITION
            if (prev != RecyclerView.NO_POSITION) {
                notifyItemChanged(prev)
            }
        }

        class VoucherViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvCode: TextView = view.findViewById(android.R.id.text1)
            val tvDesc: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VoucherViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return VoucherViewHolder(view)
        }

        override fun onBindViewHolder(holder: VoucherViewHolder, position: Int) {
            val item = items[position]
            val context = holder.itemView.context
            val titleWithQty = "${item.title} (x${item.quantity})"
            holder.tvCode.text = context.getString(R.string.voucher_item_title, item.code, titleWithQty)
            holder.tvDesc.text = item.discountText

            val isSelected = position == selectedPosition
            holder.itemView.setBackgroundColor(if (isSelected) 0xFFFFF4F1.toInt() else 0xFFFFFFFF.toInt())
            holder.tvCode.setTextColor(0xFF1A1A1A.toInt())
            holder.tvDesc.setTextColor(0xFF555555.toInt())

            holder.itemView.setOnClickListener {
                val prev = selectedPosition
                selectedPosition = holder.bindingAdapterPosition
                if (prev != RecyclerView.NO_POSITION) notifyItemChanged(prev)
                notifyItemChanged(selectedPosition)
                onClick(item)
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
