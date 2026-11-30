package com.vxnkat.coveup.data

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("coveup", Context.MODE_PRIVATE)

    /** 0 = follow system, 1 = light, 2 = dark */
    var theme: Int
        get() = sp.getInt("theme", 0)
        set(v) = sp.edit().putInt("theme", v).apply()

    /** 0 = ask every time, 1 = always PDF, 2 = keep original format */
    var imageMode: Int
        get() = sp.getInt("imageMode", 0)
        set(v) = sp.edit().putInt("imageMode", v).apply()
}
