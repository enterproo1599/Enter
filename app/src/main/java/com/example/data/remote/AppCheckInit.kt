package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

object AppCheckDiagnostics {
    @Volatile var isInitialized: Boolean = false
        internal set
    @Volatile var providerName: String = "غير مهيأ"
        internal set
    @Volatile var hasDebugSecretFromIntent: Boolean = false
        internal set
    @Volatile var statusNote: String = "لم يبدأ التهيئة"
        internal set
    @Volatile var firestoreDatabaseId: String = ""
        internal set
}

/**
 * Safe accessor for Firebase SDK singletons.
 * Ensures FirebaseApp is initialized from generated google-services.json string resources.
 */
object FirebaseAvailability {
    fun hasGoogleServicesResources(context: Context): Boolean {
        val appCtx = context.applicationContext ?: context
        val pkg = appCtx.packageName
        val appIdRes = appCtx.resources.getIdentifier("google_app_id", "string", pkg)
        val apiKeyRes = appCtx.resources.getIdentifier("google_api_key", "string", pkg)
        if (appIdRes == 0 || apiKeyRes == 0) return false
        val appId = runCatching { appCtx.getString(appIdRes) }.getOrNull().orEmpty()
        val apiKey = runCatching { appCtx.getString(apiKeyRes) }.getOrNull().orEmpty()
        return appId.isNotBlank() && apiKey.isNotBlank()
    }

    fun ensureInitialized(context: Context): Boolean {
        return try {
            val appCtx = context.applicationContext ?: context
            if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
                return true
            }
            if (FirebaseApp.initializeApp(appCtx) != null) {
                return true
            }
            val options = FirebaseOptions.fromResource(appCtx)
            if (options != null) {
                FirebaseApp.initializeApp(appCtx, options)
                return FirebaseApp.getApps(appCtx).isNotEmpty()
            }
            false
        } catch (t: Throwable) {
            Log.w(TAG, "FirebaseApp initialization failed: ${t.message}", t)
            false
        }
    }

    fun isAvailable(): Boolean = runCatching {
        FirebaseApp.getInstance()
        true
    }.getOrDefault(false)

    fun safeAuth(): FirebaseAuth? = runCatching {
        FirebaseApp.getInstance()
        Firebase.auth
    }.getOrNull()

    fun safeAuth(context: Context): FirebaseAuth? {
        if (!ensureInitialized(context)) return null
        return runCatching { Firebase.auth }.getOrNull()
    }

    fun safeFirestore(context: Context): FirebaseFirestore? = runCatching {
        if (!ensureInitialized(context)) return null
        val appCtx = context.applicationContext ?: context
        val dbId = appCtx.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        AppCheckDiagnostics.firestoreDatabaseId = runCatching {
            context.getString(R.string.firestore_database_id)
        }.getOrDefault("")

        if (!FirebaseAvailability.ensureInitialized(context)) {
            val hasResources = FirebaseAvailability.hasGoogleServicesResources(context)
            AppCheckDiagnostics.isInitialized = false
            AppCheckDiagnostics.providerName = if (hasResources) {
                "خطأ في تهيئة Firebase"
            } else {
                "الوضع المحلي (بدون Firebase)"
            }
            AppCheckDiagnostics.statusNote = if (hasResources) {
                "تم اكتشاف موارد google-services.json لكن تعذر تهيئة FirebaseApp"
            } else {
                "ملف google-services.json غير مضمن — العمل محلياً مفعّل"
            }
            Log.w(TAG, "FirebaseApp unavailable (hasResources=$hasResources); running in offline-safe mode.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit {
                    putString(DEBUG_SECRET_KEY, debugToken)
                }
                AppCheckDiagnostics.hasDebugSecretFromIntent = true
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                AppCheckDiagnostics.hasDebugSecretFromIntent = false
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            AppCheckDiagnostics.isInitialized = true
            AppCheckDiagnostics.providerName = "DebugAppCheckProviderFactory"
            AppCheckDiagnostics.statusNote = if (AppCheckDiagnostics.hasDebugSecretFromIntent) {
                "مفعّل (Debug مع توكن Intent)"
            } else {
                "مفعّل (Debug تلقائي)"
            }
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val siteKey = context.getString(R.string.recaptcha_site_key)
            if (siteKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                AppCheckDiagnostics.isInitialized = true
                AppCheckDiagnostics.providerName = "RecaptchaAppCheckProviderFactory"
                AppCheckDiagnostics.statusNote = "مفعّل (reCAPTCHA Enterprise)"
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                AppCheckDiagnostics.isInitialized = false
                AppCheckDiagnostics.providerName = "RecaptchaAppCheckProviderFactory"
                AppCheckDiagnostics.statusNote = "مفتاح recaptcha_site_key فارغ"
                Log.e(TAG, "recaptcha_site_key resource string is blank.")
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.isInitialized = false
        AppCheckDiagnostics.statusNote = "خطأ تهيئة: ${e.localizedMessage ?: "غير معروف"}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
