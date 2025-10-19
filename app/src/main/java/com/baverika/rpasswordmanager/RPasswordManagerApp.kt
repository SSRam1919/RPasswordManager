package com.baverika.rpasswordmanager

import android.app.Application
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.OnLifecycleEvent
import androidx.lifecycle.ProcessLifecycleOwner

class RPasswordManagerApp : Application(), LifecycleObserver {

    companion object {
        private const val TAG = "RPasswordManagerApp"
        lateinit var instance: RPasswordManagerApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Setup crash handler
        setupCrashHandler()

        // Setup lifecycle observer
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        Log.d(TAG, "Application created")
    }

    private fun setupCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "Uncaught exception in thread: ${thread.name}", throwable)

            // Log the crash details
            logCrashDetails(throwable)

            // Call the default handler
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun logCrashDetails(throwable: Throwable) {
        Log.e(TAG, "=== CRASH REPORT ===")
        Log.e(TAG, "Exception: ${throwable.javaClass.name}")
        Log.e(TAG, "Message: ${throwable.message}")
        Log.e(TAG, "Stack trace:")
        throwable.printStackTrace()

        // Log cause if exists
        throwable.cause?.let { cause ->
            Log.e(TAG, "Caused by: ${cause.javaClass.name}")
            Log.e(TAG, "Cause message: ${cause.message}")
        }
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_START)
    fun onMoveToForeground() {
        Log.d(TAG, "App moved to foreground")
        // App came to foreground
    }

    @OnLifecycleEvent(Lifecycle.Event.ON_STOP)
    fun onMoveToBackground() {
        Log.d(TAG, "App moved to background")
        // App went to background
    }
}