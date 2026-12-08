package com.vxnkat.coveup.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

enum class LockResult { OK, WRONG_PASSWORD, BROKEN }

/**
 * Real file encryption: AES-256-GCM, key from the password with PBKDF2.
 * The file is cut into 256 KB pieces so even large files never fill the phone's memory.
 * A locked file is stored as "<original name>.cvl". The password itself is never stored.
 */
object FileLock {
    const val EXT = "cvl"
    private const val MAGIC = "CVL1"
    private const val CHUNK = 256 * 1024
    private const val TAG = 16
    private val random = SecureRandom()

    fun isLocked(name: String): Boolean = name.endsWith(".$EXT", ignoreCase = true)

    fun plainName(name: String): String = if (isLocked(name)) name.dropLast(EXT.length + 1) else name

    private fun key(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, 120_000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    private fun iv(prefix: ByteArray, counter: Int): ByteArray {
        val out = ByteArray(12)
        System.arraycopy(prefix, 0, out, 0, 8)
        out[8] = (counter ushr 24).toByte()
        out[9] = (counter ushr 16).toByte()
        out[10] = (counter ushr 8).toByte()
        out[11] = counter.toByte()
        return out
    }

    private fun aad(counter: Int, last: Boolean): ByteArray = byteArrayOf(
        (counter ushr 24).toByte(),
        (counter ushr 16).toByte(),
        (counter ushr 8).toByte(),
        counter.toByte(),
        if (last) 1 else 0,
    )

    private fun readFully(input: InputStream, buf: ByteArray): Int {
        var total = 0
        while (total < buf.size) {
            val n = input.read(buf, total, buf.size - total)
            if (n < 0) break
            total += n
        }
        return total
    }

    fun encrypt(src: File, dest: File, password: CharArray) {
        val salt = ByteArray(16)
        val prefix = ByteArray(8)
        random.nextBytes(salt)
        random.nextBytes(prefix)
        val k = key(password, salt)
        src.inputStream().buffered().use { input ->
            dest.outputStream().buffered().use { out ->
                out.write(MAGIC.toByteArray(Charsets.US_ASCII))
                out.write(salt)
                out.write(prefix)
                var cur = ByteArray(CHUNK)
                var next = ByteArray(CHUNK)
                var curN = readFully(input, cur)
                var counter = 0
                while (true) {
                    val nextN = readFully(input, next)
                    val last = nextN == 0
                    val c = Cipher.getInstance("AES/GCM/NoPadding")
                    c.init(Cipher.ENCRYPT_MODE, k, GCMParameterSpec(128, iv(prefix, counter)))
                    c.updateAAD(aad(counter, last))
                    out.write(c.doFinal(cur, 0, curN))
                    if (last) break
                    val swap = cur
                    cur = next
                    next = swap
                    curN = nextN
                    counter++
                }
            }
        }
    }

    /** Decrypts [src] into [dest]. With dest == null only the first piece is checked (password test). */
    private fun run(src: File, dest: File?, password: CharArray): LockResult {
        try {
            src.inputStream().buffered().use { input ->
                val magic = ByteArray(4)
                val salt = ByteArray(16)
                val prefix = ByteArray(8)
                if (readFully(input, magic) != 4 || String(magic, Charsets.US_ASCII) != MAGIC) return LockResult.BROKEN
                if (readFully(input, salt) != 16 || readFully(input, prefix) != 8) return LockResult.BROKEN
                val k = key(password, salt)
                val out = dest?.outputStream()?.buffered()
                try {
                    var cur = ByteArray(CHUNK + TAG)
                    var next = ByteArray(CHUNK + TAG)
                    var curN = readFully(input, cur)
                    var counter = 0
                    while (true) {
                        if (curN < TAG) return LockResult.BROKEN
                        val nextN = readFully(input, next)
                        val last = nextN == 0
                        val c = Cipher.getInstance("AES/GCM/NoPadding")
                        c.init(Cipher.DECRYPT_MODE, k, GCMParameterSpec(128, iv(prefix, counter)))
                        c.updateAAD(aad(counter, last))
                        val plain = try {
                            c.doFinal(cur, 0, curN)
                        } catch (e: BadPaddingException) {
                            return if (counter == 0) LockResult.WRONG_PASSWORD else LockResult.BROKEN
                        }
                        out?.write(plain)
                        if (dest == null) return LockResult.OK
                        if (last) break
                        val swap = cur
                        cur = next
                        next = swap
                        curN = nextN
                        counter++
                    }
                } finally {
                    out?.close()
                }
            }
            return LockResult.OK
        } catch (e: GeneralSecurityException) {
            return LockResult.BROKEN
        } catch (e: IOException) {
            return LockResult.BROKEN
        }
    }

    fun decrypt(src: File, dest: File, password: CharArray): LockResult {
        val r = run(src, dest, password)
        if (r != LockResult.OK) dest.delete()
        return r
    }

    fun verify(src: File, password: CharArray): Boolean = run(src, null, password) == LockResult.OK
}
