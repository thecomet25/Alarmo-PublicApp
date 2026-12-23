package com.alarmo.data

import android.content.Context
import android.os.UserManager

/**
 * After a restart, Android keeps normal app storage locked until the phone is unlocked once.
 * Alarms have to be set again on boot, before that, so everything the alarm engine needs
 * lives in device-protected storage instead, the same place the stock Clock app uses.
 */
object Storage {
    fun of(context: Context): Context = context.createDeviceProtectedStorageContext()

    fun unlocked(context: Context): Boolean =
        context.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true
}
