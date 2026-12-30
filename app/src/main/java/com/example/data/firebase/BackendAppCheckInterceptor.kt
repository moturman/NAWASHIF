package com.example.data.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.android.gms.tasks.Tasks
import com.google.firebase.appcheck.FirebaseAppCheck
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

private const val TAG = "BackendAppCheck"
const val HEADER_FIREBASE_APP_CHECK = "X-Firebase-AppCheck"
private const val APP_CHECK_FETCH_TIMEOUT_SECONDS = 5L

/**
 * Attaches `X-Firebase-AppCheck` exclusively to requests targeting the configured
 * Nawashef backend origin (`BuildConfig.BACKEND_BASE_URL`) so tokens never leak to
 * third-party hosts and Cloud Functions Gen 2 can enforce `ENFORCE_APP_CHECK=true`.
 */
class BackendAppCheckInterceptor(
    private val backendBaseUrlProvider: () -> String = { BuildConfig.BACKEND_BASE_URL },
    private val tokenProvider: () -> String? = ::fetchCachedAppCheckToken
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        if (!shouldAttachToken(original.url, backendBaseUrlProvider())) {
            return chain.proceed(original)
        }
        val token = runCatching { tokenProvider()?.trim() }.getOrNull()
        if (token.isNullOrEmpty() || original.header(HEADER_FIREBASE_APP_CHECK) != null) {
            return chain.proceed(original)
        }
        val authenticated = original.newBuilder()
            .header(HEADER_FIREBASE_APP_CHECK, token)
            .build()
        return chain.proceed(authenticated)
    }

    internal fun shouldAttachToken(requestUrl: HttpUrl, rawBackendBaseUrl: String): Boolean {
        val baseUrl = rawBackendBaseUrl.trim().trimEnd('/').toHttpUrlOrNull() ?: return false
        return requestUrl.scheme.equals(baseUrl.scheme, ignoreCase = true) &&
            requestUrl.host.equals(baseUrl.host, ignoreCase = true) &&
            requestUrl.port == baseUrl.port
    }
}

private fun fetchCachedAppCheckToken(): String? {
    return try {
        val tokenResult = Tasks.await(
            FirebaseAppCheck.getInstance().getAppCheckToken(false),
            APP_CHECK_FETCH_TIMEOUT_SECONDS,
            TimeUnit.SECONDS
        )
        tokenResult.token.takeIf { it.isNotBlank() }
    } catch (e: Exception) {
        Log.w(TAG, "App Check token unavailable for backend request: ${e.javaClass.simpleName}")
        null
    }
}
