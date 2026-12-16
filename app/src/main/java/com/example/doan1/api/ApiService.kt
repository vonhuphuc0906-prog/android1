package com.example.doan1.api

import com.example.doan1.model.ApiResponse
import com.example.doan1.model.FoodResponse
import com.example.doan1.model.LoginRequest
import com.example.doan1.model.RegisterRequest
import com.example.doan1.model.User
import com.example.doan1.model.UserResponse
import com.google.gson.annotations.SerializedName 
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
    val paymentMethod: String,
    val voucherCode: String? = null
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

data class VerifyOtpRequest(
    val email: String,
    val otp: String
)

data class ResendOtpRequest(
    val email: String
)

// --- Data class cho tính năng Voucher ---
data class ClaimVoucherRequest(
    val userId: Int,
    val code: String,
    val title: String,
    val discountText: String,
    val discountPercent: Int
)

data class VoucherDto(
    @SerializedName("voucher_code") val voucherCode: String,
    @SerializedName("title") val title: String,
    @SerializedName("discount_text") val discountText: String,
    @SerializedName("discount_percent") val discountPercent: Int,
    @SerializedName("quantity") val quantity: Int
)

data class VoucherListResponse(
    val status: String,
    val message: String? = null,
    val data: List<VoucherDto>? = null
)

// --- Hộp quà may mắn ---
// --- Hộp quà may mắn ---
data class MysteryBoxRequest(
    val userId: Int
)

data class MysteryBoxReward(
    val code: String,
    val title: String,
    val discountText: String,
    val discountPercent: Int
)

data class MysteryBoxResponse(
    val status: String,
    val message: String? = null,
    val data: MysteryBoxReward? = null
)

data class MysteryBoxStatusData(
    val canOpen: Boolean,
    val nextAvailableInMs: Long = 0,
    val remainingHours: Int = 0,
    val remainingMinutes: Int = 0
)

data class MysteryBoxStatusResponse(
    val status: String,
    val message: String? = null,
    val data: MysteryBoxStatusData? = null
)
interface ApiService {

    @POST("api/register")
    fun register(@Body request: RegisterRequest): Call<ApiResponse>
    @POST("api/verify-otp")
    fun verifyOtp(@Body request: VerifyOtpRequest): Call<ApiResponse>

    @POST("api/resend-otp")
    fun resendOtp(@Body request: ResendOtpRequest): Call<ApiResponse>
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

    @POST("api/vouchers/claim")
    fun claimVoucher(@Body request: ClaimVoucherRequest): Call<ApiResponse>

    @GET("api/vouchers/{userId}")
    fun getUserVouchers(@Path("userId") userId: Int): Call<VoucherListResponse>

    @POST("api/mystery-box/open")
    fun openMysteryBox(@Body request: MysteryBoxRequest): Call<MysteryBoxResponse>

    @GET("api/mystery-box/status/{userId}")
    fun getMysteryBoxStatus(@Path("userId") userId: Int): Call<MysteryBoxStatusResponse>
}
