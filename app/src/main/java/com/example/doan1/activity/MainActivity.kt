package com.example.doan1.activity

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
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
import com.google.android.material.bottomnavigation.BottomNavigationView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerViewFoods: RecyclerView
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var btnMore: ImageButton
    private var currentUserId: Int = 1
    private var allFoods: List<Food> = emptyList()
    private var showingFavorites = false
    private var sortMode = 2 // 0: thấp->cao, 1: cao->thấp, 2: mặc định

    // Xin quyền thông báo (Android 13+)
    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) {
                Toast.makeText(this, "Bạn chưa cho phép thông báo trên thanh trạng thái", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE)
        currentUserId = sharedPreferences.getInt("USER_ID", 1)

        recyclerViewFoods = findViewById(R.id.recyclerViewFoods)
        bottomNavigationView = findViewById(R.id.bottomNavigationView)
        btnMore = findViewById(R.id.btnMore)

        recyclerViewFoods.layoutManager = LinearLayoutManager(this)

        // Thông báo: tạo channel + xin quyền ngay khi vào app
        NotificationHelper.createChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasPermission(this)) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        loadFoodsFromApi()
        setupMoreMenu()

        // Đang xem yêu thích mà bấm Back thì về toàn bộ món
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (showingFavorites) {
                    showingFavorites = false
                    refreshList()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_cart -> {
                    val intent = Intent(this, CartActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("USER_ID", currentUserId)
                    }
                    startActivity(intent)
                    true
                }
                R.id.nav_orders -> {
                    val intent = Intent(this, OrderHistoryActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("USER_ID", currentUserId)
                    }
                    startActivity(intent)
                    true
                }
                R.id.nav_profile -> {
                    val intent = Intent(this, ProfileActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra("USER_ID", currentUserId)
                    }
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }
    }

    // Quay lại từ trang khác: cập nhật lại màu tim
    override fun onResume() {
        super.onResume()
        if (allFoods.isNotEmpty()) refreshList()
    }

    // ===== MENU 3 CHẤM =====
    private fun setupMoreMenu() {
        btnMore.setOnClickListener { view ->
            PopupMenu(this, view).apply {
                menuInflater.inflate(R.menu.menu_more, menu)
                setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_map -> { openMap(); true }
                        R.id.action_search -> { openSearch(); true }
                        R.id.action_sort_price -> { showSortDialog(); true }
                        R.id.action_order_notify -> { showNotificationHistory(); true }
                        R.id.action_favorites -> { toggleFavoritesView(); true }
                        R.id.action_daily -> {
                            DailyRewardDialog.show(this@MainActivity, currentUserId) { }
                            true
                        }
                        R.id.action_vouncher -> {
                            val intent = Intent(this@MainActivity, VoucherActivity::class.java).apply {
                                putExtra("userId", currentUserId)
                            }
                            startActivity(intent)
                            true
                        }
                        else -> false
                    }
                }
                show()
            }
        }
    }

    // 1. Bản đồ
    private fun openMap() {
        val intent = Intent(this, MapActivity::class.java).apply {
            putExtra("LAT", 10.774731877180198)
            putExtra("LNG", 106.79835199050349)
        }
        startActivity(intent)
    }

    // 2. Tìm kiếm đồ ăn
    private fun openSearch() {
        val intent = Intent(this, SearchActivity::class.java).apply {
            putExtra("USER_ID", currentUserId)
        }
        startActivity(intent)
    }

    // 3. Sắp xếp theo giá
    private fun showSortDialog() {
        if (allFoods.isEmpty()) {
            Toast.makeText(this, "Chưa có danh sách món để sắp xếp", Toast.LENGTH_SHORT).show()
            return
        }

        val options = arrayOf("Giá thấp → cao", "Giá cao → thấp", "Mặc định")
        AlertDialog.Builder(this)
            .setTitle("Sắp xếp theo giá")
            .setItems(options) { _, which ->
                sortMode = which
                refreshList()
                recyclerViewFoods.scrollToPosition(0)
            }
            .show()
    }

    // 4. Thông báo đặt hàng: xem danh sách thông báo gần đây
    private fun showNotificationHistory() {
        val history = NotificationHelper.getHistory(this)

        if (history.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Thông báo đặt hàng")
                .setMessage("Chưa có thông báo nào.\nKhi bạn thêm món vào giỏ hàng, thông báo sẽ hiện ở đây.")
                .setPositiveButton("Đóng", null)
                .show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Thông báo đặt hàng (${history.size})")
            .setItems(history.toTypedArray(), null)
            .setPositiveButton("Đóng", null)
            .setNegativeButton("Xóa tất cả") { _, _ ->
                NotificationHelper.clearHistory(this)
                Toast.makeText(this, "Đã xóa thông báo", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    // 5. Yêu thích: bấm để xem món yêu thích, bấm lần nữa để xem tất cả
    private fun toggleFavoritesView() {
        if (showingFavorites) {
            showingFavorites = false
            refreshList()
            Toast.makeText(this, "Đang hiện tất cả món", Toast.LENGTH_SHORT).show()
            return
        }

        val ids = FavoriteManager.getIds(this, currentUserId)
        if (allFoods.none { ids.contains(it.id) }) {
            Toast.makeText(this, "Chưa có món yêu thích, bấm tim ở món để thêm", Toast.LENGTH_SHORT).show()
            return
        }

        showingFavorites = true
        refreshList()
        Toast.makeText(this, "Món yêu thích (bấm Yêu thích lần nữa để xem tất cả)", Toast.LENGTH_SHORT).show()
    }

    // ===== HIỂN THỊ DANH SÁCH =====
    private fun refreshList() {
        var list = allFoods
        if (showingFavorites) {
            val ids = FavoriteManager.getIds(this, currentUserId)
            list = list.filter { ids.contains(it.id) }
        }
        list = when (sortMode) {
            0 -> list.sortedBy { it.price }
            1 -> list.sortedByDescending { it.price }
            else -> list
        }
        showFoods(list)
    }

    private fun showFoods(list: List<Food>) {
        recyclerViewFoods.adapter = FoodAdapter(
            list,
            currentUserId,
            { _, _ ->
                if (showingFavorites) {
                    recyclerViewFoods.post { refreshList() }
                }
            }
        ) { food, quantity ->
            addToCart(currentUserId, food.id, quantity, food.name)
        }
    }

    // ===== API =====
    private fun loadFoodsFromApi() {
        RetrofitClient.instance.getFoods().enqueue(object : Callback<FoodResponse> {
            override fun onResponse(call: Call<FoodResponse>, response: Response<FoodResponse>) {
                if (response.isSuccessful) {
                    val apiResponse = response.body()
                    if (apiResponse?.status == "success") {
                        allFoods = apiResponse.data.orEmpty()
                        refreshList()
                    } else {
                        Toast.makeText(this@MainActivity, "Không thể tải danh sách món ăn", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Lỗi phản hồi từ Server", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<FoodResponse>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun addToCart(userId: Int, foodId: Int, quantity: Int, foodName: String) {
        val request = CartRequest(userId = userId, foodId = foodId, quantity = quantity)

        RetrofitClient.instance.addToCart(request).enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (response.isSuccessful) {
                    val res = response.body()
                    if (res?.status == "success") {
                        val msg = "Đã thêm $quantity phần '$foodName' vào giỏ hàng"
                        Toast.makeText(this@MainActivity, "$msg!", Toast.LENGTH_SHORT).show()
                        // Thông báo trên thanh trạng thái + lưu lịch sử
                        NotificationHelper.notify(this@MainActivity, "Giỏ hàng", msg)
                    } else {
                        Toast.makeText(this@MainActivity, "Lỗi: ${res?.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this@MainActivity, "Lỗi phản hồi từ Server", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                Toast.makeText(this@MainActivity, "Lỗi kết nối: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }
}
