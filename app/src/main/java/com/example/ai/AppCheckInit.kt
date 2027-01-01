package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private val appCheckInstalled = AtomicBoolean(false)
private val initLock = Any()

private fun readFirebaseStringResource(appContext: Context, name: String): String? {
    val candidatePackages = buildList {
        add(appContext.packageName)
        runCatching { appContext.resources.getResourcePackageName(com.example.R.string.app_name) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?.let { add(it) }
        add("com.example")
    }.distinct()

    for (pkg in candidatePackages) {
        val id = appContext.resources.getIdentifier(name, "string", pkg)
        if (id != 0) {
            val value = runCatching { appContext.getString(id) }.getOrNull()?.takeIf { it.isNotBlank() }
            if (value != null) return value
        }
    }
    return null
}

/**
 * Guarantees the default FirebaseApp instance exists and returns it explicitly
 * so callers (FirebaseAppCheck, Firebase.ai) never fail with
 * "Default FirebaseApp is not initialized" even on unusual device launch paths.
 */
fun ensureFirebaseApp(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    synchronized(initLock) {
        // 1. Check already-registered default app first
        runCatching { FirebaseApp.getInstance(FirebaseApp.DEFAULT_APP_NAME) }
            .getOrNull()
            ?.let { return it }

        FirebaseApp.getApps(appContext)
            .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            ?.let { return it }

        // 2. Standard auto-init from google-services resources
        runCatching { FirebaseApp.initializeApp(appContext) }
            .getOrNull()
            ?.let { return it }

        runCatching { FirebaseApp.getInstance(FirebaseApp.DEFAULT_APP_NAME) }
            .getOrNull()
            ?.let { return it }

        // 3. Explicit FirebaseOptions fallback scanning all possible resource package names
        return try {
            val appId = readFirebaseStringResource(appContext, "google_app_id")
            val apiKey = readFirebaseStringResource(appContext, "google_api_key")
            val projectId = readFirebaseStringResource(appContext, "project_id")
            if (appId != null && apiKey != null && projectId != null) {
                val builder = FirebaseOptions.Builder()
                    .setApplicationId(appId)
                    .setApiKey(apiKey)
                    .setProjectId(projectId)
                readFirebaseStringResource(appContext, "gcm_defaultSenderId")?.let {
                    builder.setGcmSenderId(it)
                }
                readFirebaseStringResource(appContext, "google_storage_bucket")?.let {
                    builder.setStorageBucket(it)
                }
                FirebaseApp.initializeApp(appContext, builder.build(), FirebaseApp.DEFAULT_APP_NAME)
            } else {
                Log.e(
                    TAG,
                    "Missing Firebase string resources in APK (appId=${appId != null}, apiKey=${apiKey != null}, projectId=${projectId != null})"
                )
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Explicit FirebaseApp fallback initialization failed", e)
            runCatching { FirebaseApp.getInstance(FirebaseApp.DEFAULT_APP_NAME) }.getOrNull()
        }
    }
}

fun ensureFirebaseInitialized(context: Context): Boolean = ensureFirebaseApp(context) != null

fun diagnoseFirebaseConfigFailure(context: Context): String {
    val appContext = context.applicationContext ?: context
    val hasAppId = readFirebaseStringResource(appContext, "google_app_id") != null
    val hasApiKey = readFirebaseStringResource(appContext, "google_api_key") != null
    val hasProjectId = readFirebaseStringResource(appContext, "project_id") != null
    return if (!hasAppId || !hasApiKey || !hasProjectId) {
        "Bản APK đang cài thiếu cấu hình Firebase (google-services.json) nên không thể gọi AI. Hãy cập nhật/tải bản Release APK mới nhất từ AI Studio (phiên bản 2.1+) rồi cài đè lên máy nhé!"
    } else {
        "Không thể khởi tạo kết nối Firebase trên máy. Hãy đóng hẳn ứng dụng rồi mở lại, hoặc cài đè bản Release APK mới nhất (2.1+)."
    }
}

fun configureAppCheck(context: Context, intent: Intent? = null): FirebaseApp? {
    return try {
        val appContext = context.applicationContext ?: context
        val firebaseApp = ensureFirebaseApp(appContext)
        if (firebaseApp == null) {
            Log.e(TAG, "FirebaseApp could not be initialized before App Check setup.")
            return null
        }

        val appCheck = FirebaseAppCheck.getInstance(firebaseApp)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = appContext.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the secret is written before provider init.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (appCheckInstalled.compareAndSet(false, true) || !debugToken.isNullOrEmpty()) {
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (appCheckInstalled.compareAndSet(false, true)) {
            val siteKey = readFirebaseStringResource(appContext, RECAPTCHA_SITE_KEY_RES)
                ?: runCatching { appContext.getString(com.example.R.string.recaptcha_site_key) }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
            if (!siteKey.isNullOrBlank()) {
                appCheck.installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found or blank in package.")
            }
        }
        firebaseApp
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        null
    }
}
