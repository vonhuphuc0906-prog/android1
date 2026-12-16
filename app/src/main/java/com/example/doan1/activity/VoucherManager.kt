package com.example.doan1.activity

import android.content.Context
import androidx.core.content.edit
import java.text.NumberFormat
import java.util.Locale

data class Voucher(
    val code: String,
    val title: String,
    val description: String,
    val minOrderAmount: Long,
    val discountAmount: Long = 0L,
    val freeShipping: Boolean = false
)

data class VoucherCalculation(
    val appliedVoucher: Voucher?,
    val discountMoney: Long,
    val finalShippingFee: Long,
    val finalTotal: Long,
    val statusMessage: String
)

object VoucherManager {
    private const val PREF = "VoucherPref"
    private const val KEY_SELECTED_CODE = "SELECTED_VOUCHER_CODE"

    private val availableVouchers: List<Voucher> = listOf(
        Voucher(
            code = "GIAM20K",
            title = "Giảm 20.000đ",
            description = "Giảm trực tiếp 20.000đ cho đơn từ 80.000đ",
            minOrderAmount = 80_000L,
            discountAmount = 20_000L,
            freeShipping = false
        ),
        Voucher(
            code = "GIAM35K",
            title = "Giảm 35.000đ",
            description = "Giảm trực tiếp 35.000đ cho đơn từ 150.000đ",
            minOrderAmount = 150_000L,
            discountAmount = 35_000L,
            freeShipping = false
        ),
        Voucher(
            code = "FREESHIP",
            title = "Miễn phí vận chuyển",
            description = "Miễn phí ship cho đơn từ 50.000đ",
            minOrderAmount = 50_000L,
            discountAmount = 0L,
            freeShipping = true
        )
    )

    fun getAvailableVouchers(): List<Voucher> = availableVouchers

    fun saveSelectedCode(context: Context, code: String?) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            if (code.isNullOrBlank()) {
                remove(KEY_SELECTED_CODE)
            } else {
                putString(KEY_SELECTED_CODE, code.trim().uppercase(Locale.getDefault()))
            }
        }
    }

    fun getSelectedCode(context: Context): String? {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY_SELECTED_CODE, null)
        return if (raw.isNullOrBlank()) null else raw
    }

    fun findVoucher(code: String): Voucher? {
        val normalized = code.trim().uppercase(Locale.getDefault())
        return availableVouchers.find { it.code.equals(normalized, ignoreCase = true) }
    }

    fun calculate(
        subtotal: Long,
        baseShippingFee: Long,
        voucherCode: String?,
        context: Context? = null,
        sendPromoNotification: Boolean = false
    ): VoucherCalculation {
        val safeSubtotal = subtotal.coerceAtLeast(0L)
        val safeShipping = baseShippingFee.coerceAtLeast(0L)

        if (voucherCode.isNullOrBlank()) {
            return VoucherCalculation(
                appliedVoucher = null,
                discountMoney = 0L,
                finalShippingFee = safeShipping,
                finalTotal = safeSubtotal + safeShipping,
                statusMessage = "Chưa áp dụng mã giảm giá"
            )
        }

        val voucher = findVoucher(voucherCode)
        if (voucher == null) {
            return VoucherCalculation(
                appliedVoucher = null,
                discountMoney = 0L,
                finalShippingFee = safeShipping,
                finalTotal = safeSubtotal + safeShipping,
                statusMessage = "Mã giảm giá không tồn tại"
            )
        }

        if (safeSubtotal < voucher.minOrderAmount) {
            return VoucherCalculation(
                appliedVoucher = null,
                discountMoney = 0L,
                finalShippingFee = safeShipping,
                finalTotal = safeSubtotal + safeShipping,
                statusMessage = "Đơn tối thiểu ${formatVnd(voucher.minOrderAmount)} để dùng ${voucher.code}"
            )
        }

        val discount = voucher.discountAmount.coerceAtMost(safeSubtotal)
        val finalShip = if (voucher.freeShipping) 0L else safeShipping
        val total = (safeSubtotal - discount).coerceAtLeast(0L) + finalShip

        if (sendPromoNotification && context != null) {
            NotificationHelper.createChannel(context)
            NotificationHelper.notify(
                context = context,
                title = "Áp dụng ưu đãi ${voucher.code}",
                message = "Đã áp dụng ${voucher.title}. Tổng thanh toán: ${formatVnd(total)}.",
                type = NotifType.PROMO,
                targetScreen = "cart"
            )
        }

        return VoucherCalculation(
            appliedVoucher = voucher,
            discountMoney = discount,
            finalShippingFee = finalShip,
            finalTotal = total,
            statusMessage = "Đã áp dụng ${voucher.code} (${voucher.title})"
        )
    }

    fun formatVnd(amount: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(Locale("vi", "VN"))
        return formatter.format(amount)
    }
}
