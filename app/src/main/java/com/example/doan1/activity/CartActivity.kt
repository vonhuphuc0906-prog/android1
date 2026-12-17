package com.example.doan1.activity

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doan1.R
import com.example.doan1.adapter.CartAdapter
import com.example.doan1.api.CartResponse
import com.example.doan1.api.CheckoutRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.model.ApiResponse
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CartActivity : AppCompatActivity() {

    private lateinit var recyclerViewCart: RecyclerView
    private lateinit var tvTotalPrice: TextView
    private lateinit var btnCheckout: Button
    private lateinit var btnBack: Button
    private lateinit var radioGroupPayment: RadioGroup
    private lateinit var radioCash: RadioButton
    private lateinit var radioQR: RadioButton
    private lateinit var layoutQR: LinearLayout
    private lateinit var btnChooseVoucher: MaterialButton
    private lateinit var tvDiscount: TextView

    private var currentUserId: Int = 1
    private var selectedVoucherCode: String? = null
    private var selectedVoucherPercent: Int = 0
    private var subtotalAmount: Double = 0.0

    companion object {
        private const val REQUEST_VOUCHER = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        currentUserId = intent.getIntExtra("USER_ID", intent.getIntExtra("userId", 1))

        recyclerViewCart = findViewById(R.id.recyclerViewCart)
        tvTotalPrice = findViewById(R.id.tvTotalPrice)
        btnCheckout = findViewById(R.id.btnCheckout)
        btnBack = findViewById(R.id.btnBack)

        radioGroupPayment = findViewById(R.id.radioGroupPayment)
        radioCash = findViewById(R.id.radioCash)
        radioQR = findViewById(R.id.radioQR)
        layoutQR = findViewById(R.id.layoutQR)

        btnChooseVoucher = findViewById(R.id.btnChooseVoucher)
        tvDiscount = findViewById(R.id.tvDiscount)

        recyclerViewCart.layoutManager = LinearLayoutManager(this)

        radioGroupPayment.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.radioQR) {
                layoutQR.visibility = View.VISIBLE
                btnCheckout.text = "Đã thanh toán & Đặt hàng"
            } else {
                layoutQR.visibility = View.GONE
                btnCheckout.text = "Đặt hàng ngay"
            }
        }

        btnBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("USER_ID", currentUserId)
            }
            startActivity(intent)
            finish()
        }

        btnChooseVoucher.setOnClickListener {
            val intent = Intent(this, VoucherActivity::class.java)
            intent.putExtra("userId", currentUserId)
            intent.putExtra("USER_ID", currentUserId)
            startActivityForResult(intent, REQUEST_VOUCHER)
        }

        btnCheckout.setOnClickListener {
            checkoutCart()
        }
    }

    override fun onResume() {
        super.onResume()
        loadCartData()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VOUCHER && resultCode == Activity.RESULT_OK) {
            val code = data?.getStringExtra("voucher_code")
            if (!code.isNullOrEmpty()) {
                selectedVoucherCode = code
                selectedVoucherPercent = parseVoucherPercent(code)
                updateTotalPriceUI()
                Toast.makeText(
                    this,
                    "Đã áp dụng voucher $code (-$selectedVoucherPercent%)",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun parseVoucherPercent(code: String): Int {
        val upper = code.uppercase()
        return when {
            upper.startsWith("GIAM") -> upper.removePrefix("GIAM").toIntOrNull() ?: 0
            upper.startsWith("BOX") -> upper.removePrefix("BOX").toIntOrNull() ?: 0
            else -> 0
        }
    }

    private fun loadCartData() {
        RetrofitClient.instance.getCartItems(currentUserId).enqueue(object : Callback<CartResponse> {
            override fun onResponse(call: Call<CartResponse>, response: Response<CartResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val cartList = response.body()?.data ?: emptyList()

                    var total = 0.0
                    cartList.forEach { item ->
                        total += item.price * item.quantity
                    }
                    subtotalAmount = total

                    if (cartList.isEmpty()) {
                        selectedVoucherCode = null
                        selectedVoucherPercent = 0
                    }

                    updateTotalPriceUI()

                    val adapter = CartAdapter(cartList) { cartId ->
                        deleteCartItem(cartId)
                    }
                    recyclerViewCart.adapter = adapter
                }
            }
            override fun onFailure(call: Call<CartResponse>, t: Throwable) {
                Toast.makeText(this@CartActivity, "Lỗi tải giỏ hàng", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun updateTotalPriceUI() {
        val discountAmount = subtotalAmount * selectedVoucherPercent / 100.0
        val finalTotal = subtotalAmount - discountAmount

        if (selectedVoucherPercent > 0 && selectedVoucherCode != null) {
            tvDiscount.visibility = View.VISIBLE
            tvDiscount.text = "Đã giảm ($selectedVoucherCode): -${String.format("%.0f", discountAmount)} đ"
        } else {
            tvDiscount.visibility = View.GONE
        }

        tvTotalPrice.text = "Tổng tiền: ${String.format("%.0f", finalTotal)} đ"
    }

    private fun deleteCartItem(cartId: Int) {
        RetrofitClient.instance.removeFromCart(cartId).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@CartActivity, "Đã xóa sản phẩm khỏi giỏ hàng", Toast.LENGTH_SHORT).show()
                    loadCartData()
                } else {
                    Toast.makeText(this@CartActivity, "Không thể xóa sản phẩm", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@CartActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun checkoutCart() {
        val paymentMethod = if (radioQR.isChecked) "qrcode" else "cash"
        val request = CheckoutRequest(
            userId = currentUserId,
            paymentMethod = paymentMethod,
            voucherCode = selectedVoucherCode
        )

        RetrofitClient.instance.checkoutCart(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    NotificationHelper.notify(
                        this@CartActivity,
                        currentUserId,
                        "Đặt hàng thành công",
                        "Đơn hàng của bạn đang được giao."
                    )
                    Toast.makeText(
                        this@CartActivity,
                        "Đặt hàng thành công! Đơn hàng đang được giao.",
                        Toast.LENGTH_LONG
                    ).show()

                    selectedVoucherCode = null
                    selectedVoucherPercent = 0

                    val intent = Intent(this@CartActivity, OrderHistoryActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("USER_ID", currentUserId)
                    }
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(
                        this@CartActivity,
                        "Giỏ hàng đang trống hoặc lỗi thanh toán",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@CartActivity, "Lỗi kết nối", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
