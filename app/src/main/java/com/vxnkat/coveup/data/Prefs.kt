package com.vxnkat.coveup.data

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("coveup", Context.MODE_PRIVATE)

    /** 0 = system, 1 = light, 2 = dark, 3 = crimson, 4 = nebula */
    var theme: Int
        get() = sp.getInt("theme", 0).coerceIn(0, 4)
        set(v) = sp.edit().putInt("theme", v).apply()

    /** What to do with images that are imported (see [ImageFormat]). */
    var imageFormat: ImageFormat
        get() = ImageFormat.fromKey(sp.getString("imageFormat", null))
        set(v) = sp.edit().putString("imageFormat", v.key).apply()
}
