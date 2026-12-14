package com.example.doan1.activity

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
import com.example.doan1.api.CheckoutRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.api.CartResponse
import com.example.doan1.model.ApiResponse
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

    private var currentUserId: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        currentUserId = intent.getIntExtra("USER_ID", 1)

        recyclerViewCart = findViewById(R.id.recyclerViewCart)
        tvTotalPrice = findViewById(R.id.tvTotalPrice)
        btnCheckout = findViewById(R.id.btnCheckout)
        btnBack = findViewById(R.id.btnBack)


        radioGroupPayment = findViewById(R.id.radioGroupPayment)
        radioCash = findViewById(R.id.radioCash)
        radioQR = findViewById(R.id.radioQR)
        layoutQR = findViewById(R.id.layoutQR)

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

   
btnCheckout.setOnClickListener {
            checkoutCart()
        }
    }

    override fun onResume() {
        super.onResume()
     
        loadCartData()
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
                    tvTotalPrice.text = "Tổng tiền: $total đ"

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
        val request = CheckoutRequest(userId = currentUserId, paymentMethod = paymentMethod)

        RetrofitClient.instance.checkoutCart(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
if (response.isSuccessful && response.body()?.status == "success") {
                    Toast.makeText(this@CartActivity, "Đặt hàng thành công! Đơn hàng đang được giao.", Toast.LENGTH_LONG).show()

                 
                    val intent = Intent(this@CartActivity, OrderHistoryActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("USER_ID", currentUserId)
                    }
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this@CartActivity, "Giỏ hàng đang trống hoặc lỗi thanh toán", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@CartActivity, "Lỗi kết nối", Toast.LENGTH_SHORT).show()
            }
        })
    }
}
