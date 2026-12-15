package com.rinaroute.firewall.apps

import android.graphics.drawable.Drawable

data class InstalledApp(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val icon: Drawable? = null,
    val uid: Int = -1,
    val isAllowed: Boolean = true
)
