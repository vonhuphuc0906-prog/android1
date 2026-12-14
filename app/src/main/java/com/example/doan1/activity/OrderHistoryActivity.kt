package com.example.doan1.activity

import android.content.Intent
import android.os.Bundle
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
import com.example.doan1.api.OrderItem
import com.example.doan1.api.OrderResponse
import com.example.doan1.api.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OrderHistoryActivity : AppCompatActivity() {

    private lateinit var recyclerViewOrders: RecyclerView
    private lateinit var btnBack: Button
    private var currentUserId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orders)

        currentUserId = intent.getIntExtra("USER_ID", -1)

        recyclerViewOrders = findViewById(R.id.recyclerViewOrders)
        btnBack = findViewById(R.id.btnBack)

        recyclerViewOrders.layoutManager = LinearLayoutManager(this)

        // Xử lý sự kiện bấm nút Quay lại
        btnBack.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra("USER_ID", currentUserId)
            }
            startActivity(intent)
            finish()
        }

        // Gọi API tải lịch sử đơn hàng
        loadOrderHistory()
    }

    private fun loadOrderHistory() {
        RetrofitClient.instance.getOrderHistory(currentUserId).enqueue(object : Callback<OrderResponse> {
            override fun onResponse(call: Call<OrderResponse>, response: Response<OrderResponse>) {
                if (response.isSuccessful && response.body()?.status == "success") {
                    val orderList = response.body()?.data ?: emptyList()

                    if (orderList.isEmpty()) {
                        Toast.makeText(this@OrderHistoryActivity, "Chưa có đơn hàng nào", Toast.LENGTH_SHORT).show()
                    }

                    // Gắn Adapter hiển thị danh sách đơn hàng lên RecyclerView
                    val adapter = OrderHistoryAdapter(orderList)
                    recyclerViewOrders.adapter = adapter
                } else {
                    Toast.makeText(this@OrderHistoryActivity, "Không thể tải lịch sử đơn hàng", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<OrderResponse>, t: Throwable) {
                Toast.makeText(this@OrderHistoryActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}

// ==========================================
// 🌟 ADAPTER HIỂN THỊ DANH SÁCH LỊCH SỬ ĐƠN HÀNG
// ==========================================
class OrderHistoryAdapter(private val orderList: List<OrderItem>) :
    RecyclerView.Adapter<OrderHistoryAdapter.OrderViewHolder>() {

    class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFoodName: TextView = itemView.findViewById(R.id.tvFoodName)
        val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        val tvTotalPrice: TextView = itemView.findViewById(R.id.tvTotalPrice)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
        val tvPaymentMethod: TextView = itemView.findViewById(R.id.tvPaymentMethod)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        // Sử dụng lại file item layout cho đơn hàng (hoặc item_order.xml của mày)
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val item = orderList[position]
        holder.tvFoodName.text = item.foodName
        holder.tvQuantity.text = "Số lượng: ${item.quantity}"
        holder.tvTotalPrice.text = "Tổng tiền: ${item.totalPrice} đ"
        holder.tvStatus.text = "Trạng thái: ${item.status}"
        holder.tvDate.text = "Thời gian: ${item.createdAt}"
        holder.tvPaymentMethod.text = "Thanh toán: ${if (item.paymentMethod == "qrcode") "Chuyển khoản QR" else "Tiền mặt (COD)"}"
    }

    override fun getItemCount(): Int = orderList.size
}
