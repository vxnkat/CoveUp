package com.vxnkat.coveup.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cove Up's own lock (separate from the phone's lock screen).
 * PINs and patterns are never stored: only a salted PBKDF2 hash is kept in private storage.
 */
class Security(ctx: Context) {
    private val sp = ctx.getSharedPreferences("coveup_security", Context.MODE_PRIVATE)
    private val random = SecureRandom()

    val hasPin: Boolean get() = sp.contains("pin_hash")
    val hasPattern: Boolean get() = sp.contains("pat_hash")
    val enabled: Boolean get() = hasPin || hasPattern

    val pinLength: Int get() = sp.getInt("pin_len", 4)

    var biometric: Boolean
        get() = sp.getBoolean("biometric", false)
        set(v) = sp.edit().putBoolean("biometric", v).apply()

    /** Seconds the app may stay in the background before it locks again (0 = immediately). */
    var autoLockSec: Int
        get() = sp.getInt("auto_lock", 0)
        set(v) = sp.edit().putInt("auto_lock", v).apply()

    /** Folders that ask for the app PIN / pattern / fingerprint before they open. */
    var lockedFolders: Set<String>
        get() = HashSet(sp.getStringSet("locked_folders", emptySet()) ?: emptySet())
        set(v) = sp.edit().putStringSet("locked_folders", HashSet(v)).apply()

    var secureScreen: Boolean
        get() = sp.getBoolean("secure_screen", false)
        set(v) = sp.edit().putBoolean("secure_screen", v).apply()

    fun setPin(pin: String) = store("pin", pin).also { sp.edit().putInt("pin_len", pin.length).apply() }
    fun checkPin(pin: String): Boolean = check("pin", pin)
    fun clearPin() {
        sp.edit().remove("pin_salt").remove("pin_hash").remove("pin_len").apply()
    }

    fun setPattern(p: List<Int>) = store("pat", p.joinToString("-"))
    fun checkPattern(p: List<Int>): Boolean = check("pat", p.joinToString("-"))
    fun clearPattern() {
        sp.edit().remove("pat_salt").remove("pat_hash").apply()
    }

    // ---- every locked folder has its own PIN, pattern or password (not the app lock) ----

    private fun flp(folder: String) = "fl:$folder"

    /** "pin", "pattern" or "password". Null = no own lock (a folder locked in v1.0.4 uses the app lock). */
    fun folderLockType(folder: String): String? = sp.getString("${flp(folder)}_type", null)

    fun folderPinLength(folder: String): Int = sp.getInt("${flp(folder)}_len", 4)

    fun setFolderLock(folder: String, type: String, secret: String) {
        store(flp(folder), secret)
        sp.edit()
            .putString("${flp(folder)}_type", type)
            .putInt("${flp(folder)}_len", if (type == "pin") secret.length else 0)
            .apply()
    }

    fun checkFolderLock(folder: String, secret: String): Boolean = check(flp(folder), secret)

    fun clearFolderLock(folder: String) {
        val p = flp(folder)
        sp.edit().remove("${p}_salt").remove("${p}_hash").remove("${p}_type").remove("${p}_len").apply()
    }

    fun renameFolderLock(old: String, newName: String) {
        val type = folderLockType(old) ?: return
        val salt = sp.getString("${flp(old)}_salt", null) ?: return
        val hash = sp.getString("${flp(old)}_hash", null) ?: return
        val len = sp.getInt("${flp(old)}_len", 4)
        sp.edit()
            .putString("${flp(newName)}_salt", salt)
            .putString("${flp(newName)}_hash", hash)
            .putString("${flp(newName)}_type", type)
            .putInt("${flp(newName)}_len", len)
            .apply()
        clearFolderLock(old)
    }

    private fun store(prefix: String, secret: String) {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        sp.edit()
            .putString("${prefix}_salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("${prefix}_hash", hash(secret, salt))
            .apply()
    }

    private fun check(prefix: String, secret: String): Boolean {
        val saltText = sp.getString("${prefix}_salt", null) ?: return false
        val saved = sp.getString("${prefix}_hash", null) ?: return false
        val salt = Base64.decode(saltText, Base64.NO_WRAP)
        return MessageDigest.isEqual(hash(secret, salt).toByteArray(), saved.toByteArray())
    }

    private fun hash(secret: String, salt: ByteArray): String {
        val spec = PBEKeySpec(secret.toCharArray(), salt, 100_000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
