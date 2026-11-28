package com.termicast.app.ui

import android.content.Context
import android.content.ContextWrapper
import com.termicast.app.MainActivity

fun Context.findMainActivity(): MainActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is MainActivity) return current
        current = current.baseContext
    }
    return current as? MainActivity
}
