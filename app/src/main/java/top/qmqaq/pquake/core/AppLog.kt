package top.qmqaq.pquake.core

import android.util.Log

object AppLog {
    private const val TAG = "PocketQuake"

    @Volatile var debugMode: Boolean = false

    fun d(tag: String, message: String) {
        if (debugMode) safeLog { Log.d(TAG, "[$tag] $message") }
    }

    fun i(tag: String, message: String) {
        safeLog { Log.i(TAG, "[$tag] $message") }
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        safeLog {
            if (throwable != null) Log.w(TAG, "[$tag] $message", throwable)
            else Log.w(TAG, "[$tag] $message")
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        safeLog {
            if (throwable != null) Log.e(TAG, "[$tag] $message", throwable)
            else Log.e(TAG, "[$tag] $message")
        }
    }

    private inline fun safeLog(block: () -> Unit) {
        try {
            block()
        } catch (_: RuntimeException) {
            // 本地 JVM 单测环境中 android.util.Log 是未实现桩，日志不能影响业务路径。
        }
    }
}
