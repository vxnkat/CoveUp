package com.vxnkat.coveup.data

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("coveup", Context.MODE_PRIVATE)

    /** 0 = system, 1 = light, 2 = dark, 3 = crimson, 4 = nebula (old Gradient / RGB become Dark) */
    var theme: Int
        get() = sp.getInt("theme", 0).let { if (it in 0..4) it else 2 }
        set(v) = sp.edit().putInt("theme", v).apply()

    /** What to do with images that are imported (see [ImageFormat]). */
    var imageFormat: ImageFormat
        get() = ImageFormat.fromKey(sp.getString("imageFormat", null))
        set(v) = sp.edit().putString("imageFormat", v.key).apply()

    /** Automatic daily backup (kept in the app, latest 5). */
    var autoBackup: Boolean
        get() = sp.getBoolean("autoBackup", true)
        set(v) = sp.edit().putBoolean("autoBackup", v).apply()

    var lastAutoBackup: Long
        get() = sp.getLong("lastAutoBackup", 0L)
        set(v) = sp.edit().putLong("lastAutoBackup", v).apply()

    /** Version code the user has already been told about (0 = never seen the tour). */
    var lastSeenVersion: Int
        get() = sp.getInt("lastSeenVersion", 0)
        set(v) = sp.edit().putInt("lastSeenVersion", v).apply()

    /** True when an older version of the app already saved some settings. */
    fun hasAnyKey(): Boolean = sp.all.isNotEmpty()

    /** Favourite files as "folder/name". */
    var favourites: Set<String>
        get() = HashSet(sp.getStringSet("favourites", emptySet()) ?: emptySet())
        set(v) = sp.edit().putStringSet("favourites", HashSet(v)).apply()

    /** 0 = name, 1 = date, 2 = size */
    var sortKey: Int
        get() = sp.getInt("sortKey", 1)
        set(v) = sp.edit().putInt("sortKey", v).apply()

    var sortDesc: Boolean
        get() = sp.getBoolean("sortDesc", true)
        set(v) = sp.edit().putBoolean("sortDesc", v).apply()

    var gridView: Boolean
        get() = sp.getBoolean("gridView", false)
        set(v) = sp.edit().putBoolean("gridView", v).apply()
}
