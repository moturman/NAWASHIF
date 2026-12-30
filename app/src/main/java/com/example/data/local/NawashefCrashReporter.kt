package com.example.data.local

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

data class CrashLogRecord(
    val timestampEpochMs: Long,
    val tag: String,
    val exceptionType: String,
    val message: String,
    val isFatal: Boolean
)

/**
 * Lightweight local crash & non-fatal error ring buffer.
 * Captures strictly diagnostic exception metadata (no PII, tokens, or health data)
 * and always chains to Android's default uncaught exception handler.
 */
object NawashefCrashReporter {
    private const val TAG = "NawashefCrashReporter"
    private const val PREFS_NAME = "nawashef_crash_logs"
    private const val KEY_ENTRIES = "entries"
    private const val MAX_ENTRIES = 15

    @Volatile
    private var installed = false

    @Volatile
    private var appContext: Context? = null

    fun install(context: Context) {
        appContext = context.applicationContext
        if (installed) return
        synchronized(this) {
            if (installed) return
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                runCatching {
                    persistEntry(
                        context = appContext,
                        tag = "UNCAUGHT:${thread.name}",
                        throwable = throwable,
                        isFatal = true
                    )
                }
                previousHandler?.uncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    fun recordNonFatal(tag: String, throwable: Throwable, context: Context? = null) {
        Log.e(TAG, "Non-fatal [$tag]: ${throwable.javaClass.simpleName}", throwable)
        persistEntry(context ?: appContext, tag, throwable, isFatal = false)
    }

    fun readEntries(context: Context): List<CrashLogRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ENTRIES, null)
            .orEmpty()
        return parseEntriesJson(raw)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ENTRIES)
            .apply()
    }

    internal fun appendToJsonArray(
        existingRaw: String?,
        record: CrashLogRecord,
        maxEntries: Int = MAX_ENTRIES
    ): String {
        val existing = parseEntriesJson(existingRaw.orEmpty())
        val updated = (listOf(record) + existing).take(maxEntries.coerceAtLeast(1))
        val array = JSONArray()
        updated.forEach { entry ->
            array.put(
                JSONObject()
                    .put("ts", entry.timestampEpochMs)
                    .put("tag", entry.tag.take(64))
                    .put("type", entry.exceptionType.take(80))
                    .put("msg", sanitizeMessage(entry.message))
                    .put("fatal", entry.isFatal)
            )
        }
        return array.toString()
    }

    internal fun parseEntriesJson(raw: String): List<CrashLogRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { idx ->
                val obj = array.optJSONObject(idx) ?: return@mapNotNull null
                CrashLogRecord(
                    timestampEpochMs = obj.optLong("ts", 0L),
                    tag = obj.optString("tag", "unknown"),
                    exceptionType = obj.optString("type", "Exception"),
                    message = obj.optString("msg", ""),
                    isFatal = obj.optBoolean("fatal", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun sanitizeMessage(raw: String): String {
        return raw
            .replace(Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}"""), "[email]")
            .replace(Regex("""(?i)(bearer|token|key|secret|password)\s*[:=]\s*\S+"""), "$1=[redacted]")
            .take(180)
    }

    private fun persistEntry(context: Context?, tag: String, throwable: Throwable, isFatal: Boolean) {
        val ctx = context ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val record = CrashLogRecord(
            timestampEpochMs = System.currentTimeMillis(),
            tag = tag,
            exceptionType = throwable.javaClass.simpleName,
            message = throwable.message.orEmpty(),
            isFatal = isFatal
        )
        val updated = appendToJsonArray(prefs.getString(KEY_ENTRIES, null), record, MAX_ENTRIES)
        val editor = prefs.edit().putString(KEY_ENTRIES, updated)
        if (isFatal) editor.commit() else editor.apply()
    }
}
