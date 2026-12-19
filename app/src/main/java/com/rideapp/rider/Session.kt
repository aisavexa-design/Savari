package com.rideapp.rider

import android.content.Context

/**
 * Login ek baar hota hai aur SharedPreferences mein save rehta hai.
 * Logout hone tak dobara OTP nahi mangta.
 */
object Session {
    private const val PREFS = "ride_session"
    private const val KEY_LOGGED_IN = "logged_in"
    private const val KEY_PHONE = "phone"
    private const val KEY_NAME = "name"
    private const val KEY_PERM_ASKED = "perm_asked"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isLoggedIn(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_LOGGED_IN, false)

    fun phone(ctx: Context): String = prefs(ctx).getString(KEY_PHONE, "").orEmpty()

    fun name(ctx: Context): String = prefs(ctx).getString(KEY_NAME, "").orEmpty()

    fun saveLogin(ctx: Context, phone: String, name: String) {
        prefs(ctx).edit()
            .putBoolean(KEY_LOGGED_IN, true)
            .putString(KEY_PHONE, phone)
            .putString(KEY_NAME, name)
            .apply()
    }

    fun logout(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_LOGGED_IN, false).apply()
    }

    fun permissionsAsked(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_PERM_ASKED, false)

    fun markPermissionsAsked(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_PERM_ASKED, true).apply()
    }
}
