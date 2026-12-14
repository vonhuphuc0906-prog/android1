package com.example.doan1.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.doan1.R
import com.example.doan1.adapter.FoodAdapter
import com.example.doan1.api.CartRequest
import com.example.doan1.api.RetrofitClient
import com.example.doan1.model.ApiResponse
import com.example.doan1.model.Food
import com.example.doan1.model.FoodResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.Normalizer

class SearchActivity : AppCompatActivity() {

    private lateinit var recyclerSearch: RecyclerView
    private lateinit var edtSearch: EditText
    private lateinit var tvEmpty: TextView
    private var allFoods: List<Food> = emptyList()
    private var currentUserId: Int = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        currentUserId = intent.getIntExtra("USER_ID", 1)

        recyclerSearch = findViewById(R.id.recyclerSearch)
        edtSearch = findViewById(R.id.edtSearch)
        tvEmpty = findViewById(R.id.tvEmpty)
        recyclerSearch.layoutManager = LinearLayoutManager(this)

        // Nút quay lại -> về trang chính
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Gõ đến đâu lọc đến đó
        edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterFoods(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        loadFoods()
    }

    // Tải danh sách món từ server
    private fun loadFoods() {
        RetrofitClient.instance.getFoods().enqueue(object : Callback<FoodResponse> {
            override fun onResponse(call: Call<FoodResponse>, response: Response<FoodResponse>) {
                val body = response.body()
                if (response.isSuccessful && body?.status == "success") {
                    allFoods = body.data.orEmpty()
                    filterFoods(edtSearch.text.toString())
                } else {
                    Toast.makeText(this@SearchActivity, "Không tải được danh sách món", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<FoodResponse>, t: Throwable) {
                Toast.makeText(this@SearchActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
            }
            })
    }

    // Bỏ dấu + chữ thường để tìm dễ hơn (gõ "bun bo" vẫn ra "Bún bò")
    private fun normalize(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .trim()
    }

    // Lọc danh sách theo từ khóa rồi hiển thị
    private fun filterFoods(keyword: String) {
        val key = normalize(keyword)
        val result = if (key.isEmpty()) {
            allFoods
        } else {
            allFoods.filter { normalize(it.name).contains(key) }
        }

        recyclerSearch.adapter = FoodAdapter(result, currentUserId) { food, quantity ->
            addToCart(food.id, quantity, food.name)
        }

        tvEmpty.visibility =
            if (result.isEmpty() && allFoods.isNotEmpty()) View.VISIBLE else View.GONE
    }

    // Thêm món vào giỏ hàng (giống trang chủ)
    private fun addToCart(foodId: Int, quantity: Int, foodName: String) {
        val request = CartRequest(userId = currentUserId, foodId = foodId, quantity = quantity)

        RetrofitClient.instance.addToCart(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                val res = response.body()
                if (response.isSuccessful && res?.status == "success") {
                    Toast.makeText(
                        this@SearchActivity,
                        "Đã thêm $quantity phần '$foodName' vào giỏ hàng!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(this@SearchActivity, "Lỗi: ${res?.message}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@SearchActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
