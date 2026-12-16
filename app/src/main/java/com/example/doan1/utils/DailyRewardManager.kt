package com.example.doan1.utils

import android.content.Context
import androidx.core.content.edit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DailyRewardState(
    val streakDays: Int,
    val checkedInToday: Boolean,
    val lastRewardPoints: Int,
    val totalPoints: Int,
    val voucherReady: Boolean,
    val vouchers: List<String>
)

data class CheckInOutcome(
    val alreadyCheckedIn: Boolean,
    val newStreakDays: Int,
    val pointsAwarded: Int,
    val voucherReady: Boolean
)

object DailyRewardManager {
    const val VOUCHER_CODE = "GIAM35"
    const val VOUCHER_PERCENT = 35

    // Voucher mặc định cho mọi user
    const val DEFAULT_VOUCHER_CODE = "GIAM10"
    const val DEFAULT_VOUCHER_PERCENT = 10

    private const val PREF = "DailyReward"
    private val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun k(userId: Int, name: String): String = "${name}_$userId"

    private fun today(): String = fmt.format(Calendar.getInstance().time)

    private fun yesterday(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        return fmt.format(c.time)
    }

    fun rewardForStreakDay(day: Int): Pair<Int, String?> = when (day) {
        1, 2 -> 10 to null
        3, 4 -> 15 to null
        5, 6 -> 20 to null
        else -> 50 to null
    }

    fun percentOf(code: String): Int = when (code.uppercase(Locale.US)) {
        VOUCHER_CODE -> VOUCHER_PERCENT
        DEFAULT_VOUCHER_CODE -> DEFAULT_VOUCHER_PERCENT
        else -> 0
    }

    fun getVouchers(context: Context, userId: Int): List<String> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(k(userId, "vouchers"), "")
            .orEmpty()
        return if (raw.isBlank()) emptyList() else raw.split(",")
    }

    private fun saveVouchers(context: Context, userId: Int, list: List<String>) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            putString(k(userId, "vouchers"), list.joinToString(","))
        }
    }

    fun useVoucher(context: Context, userId: Int, code: String): Boolean {
        val list = getVouchers(context, userId).toMutableList()
        val removed = list.remove(code)
        if (removed) {
            saveVouchers(context, userId, list)
        }
        return removed
    }

    fun getState(context: Context, userId: Int): DailyRewardState {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val last = p.getString(k(userId, "last"), "") ?: ""
        var streak = p.getInt(k(userId, "streak"), 0)

        if (last != today() && last != yesterday()) {
            streak = 0
        }

        return DailyRewardState(
            streakDays = streak,
            checkedInToday = last == today(),
            lastRewardPoints = p.getInt(k(userId, "lastPts"), 0),
            totalPoints = p.getInt(k(userId, "points"), 0),
            voucherReady = p.getBoolean(k(userId, "pending"), false),
            vouchers = getVouchers(context, userId)
        )
    }

    fun checkIn(context: Context, userId: Int): CheckInOutcome {
        val state = getState(context, userId)
        if (state.checkedInToday) {
            return CheckInOutcome(true, state.streakDays, 0, state.voucherReady)
        }

        val newStreak = if (state.streakDays >= 7) 1 else state.streakDays + 1
        val pair = rewardForStreakDay(newStreak)
        val pts = pair.first
        val reachedSeven = newStreak == 7

        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit {
            putString(k(userId, "last"), today())
            putInt(k(userId, "streak"), newStreak)
            putInt(k(userId, "lastPts"), pts)
            putInt(k(userId, "points"), state.totalPoints + pts)
            if (reachedSeven) {
                putBoolean(k(userId, "pending"), true)
            }
        }

        return CheckInOutcome(false, newStreak, pts, state.voucherReady || reachedSeven)
    }

    fun claimVoucher(context: Context, userId: Int): String? {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val pending = p.getBoolean(k(userId, "pending"), false)

        val list = getVouchers(context, userId).toMutableList()
        val alreadyHas = list.any { it.equals(VOUCHER_CODE, ignoreCase = true) }

        if (!alreadyHas) {
            list.add(VOUCHER_CODE)
        }

        p.edit {
            putString(k(userId, "vouchers"), list.joinToString(","))
            if (pending) {
                putBoolean(k(userId, "pending"), false)
            }
        }

        return VOUCHER_CODE
    }
}
