package com.example.doan1.api

import com.example.doan1.model.ApiResponse
import com.example.doan1.model.FoodResponse
import com.example.doan1.model.LoginRequest
import com.example.doan1.model.RegisterRequest
import com.example.doan1.model.User
import com.example.doan1.model.UserResponse
import com.google.gson.annotations.SerializedName // 👈 Thêm dòng import này vào đầu file
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.DELETE
// --- Data class cho tính năng Giỏ hàng & Thanh toán ---
data class CartRequest(
    val userId: Int,
    val foodId: Int,
    val quantity: Int
)

data class CheckoutRequest(
    val userId: Int,
    val paymentMethod: String // Thêm trường hợp này: "cash" hoặc "qrcode"
)

data class CartItem(
    val cart_id: Int,
    val quantity: Int,
    val food_id: Int,
    val name: String,
    val price: Double,
    val image: String?
)

data class CartResponse(
    val status: String,
    val message: String,
    val data: List<CartItem>?
)
data class OrderItem(
    @SerializedName("order_id") val orderId: Int,
    val quantity: Int,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("payment_method") val paymentMethod: String,
    val status: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("food_name") val foodName: String,
    @SerializedName("food_image") val foodImage: String?
)

data class OrderResponse(
    val status: String,
    val message: String,
    val data: List<OrderItem>?
)
interface ApiService {

    @POST("api/register")
    fun register(@Body request: RegisterRequest): Call<ApiResponse>

    @POST("api/login")
    fun login(@Body request: LoginRequest): Call<ApiResponse>

    @GET("api/foods")
    fun getFoods(): Call<FoodResponse>

    @GET("api/user/{id}")
    fun getUserProfile(@Path("id") userId: Int): Call<UserResponse>

    @PUT("api/user/update")
    fun updateUserProfile(@Body user: User): Call<ApiResponse>

    // --- Các API dành riêng cho Giỏ hàng & Thanh toán ---
    @POST("api/cart/add")
    fun addToCart(@Body request: CartRequest): Call<ApiResponse>

    @GET("api/cart/{userId}")
    fun getCartItems(@Path("userId") userId: Int): Call<CartResponse>

    @POST("api/cart/checkout")
    fun checkoutCart(@Body request: CheckoutRequest): Call<ApiResponse>

    @DELETE("api/cart/remove/{cartId}")
    fun removeFromCart(@Path("cartId") cartId: Int): Call<ApiResponse>

    @GET("api/orders/{userId}")
    fun getOrderHistory(@Path("userId") userId: Int): Call<OrderResponse>
}
