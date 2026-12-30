package com.example

import com.example.data.firebase.BackendAppCheckInterceptor
import com.example.data.firebase.HEADER_FIREBASE_APP_CHECK
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackendAppCheckInterceptorTest {

    private fun buildClient(baseUrl: String, token: String?, captured: MutableList<Request>): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(
                BackendAppCheckInterceptor(
                    backendBaseUrlProvider = { baseUrl },
                    tokenProvider = { token }
                )
            )
            .addInterceptor { chain ->
                captured += chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody())
                    .build()
            }
            .build()
    }

    @Test
    fun attachesAppCheckHeaderForMatchingBackendOrigin() {
        val captured = mutableListOf<Request>()
        val client = buildClient(
            baseUrl = "https://gen-lang-client-0571508182.web.app/",
            token = "appcheck-test-token",
            captured = captured
        )
        client.newCall(
            Request.Builder()
                .url("https://gen-lang-client-0571508182.web.app/api/scanner/quota")
                .build()
        ).execute().close()

        assertEquals("appcheck-test-token", captured.single().header(HEADER_FIREBASE_APP_CHECK))
    }

    @Test
    fun doesNotLeakAppCheckHeaderToDifferentHostOrSchemeOrPort() {
        val captured = mutableListOf<Request>()
        val client = buildClient(
            baseUrl = "https://gen-lang-client-0571508182.web.app",
            token = "appcheck-secret-token",
            captured = captured
        )
        listOf(
            "https://evil.example.com/api/shifo",
            "http://gen-lang-client-0571508182.web.app/api/shifo",
            "https://gen-lang-client-0571508182.web.app:8443/api/shifo"
        ).forEach { url ->
            client.newCall(Request.Builder().url(url).build()).execute().close()
        }

        captured.forEach { req ->
            assertNull("Must not leak App Check token to ${req.url}", req.header(HEADER_FIREBASE_APP_CHECK))
        }
    }

    @Test
    fun proceedsCleanlyWhenTokenUnavailableOrBaseUrlUnset() {
        val captured = mutableListOf<Request>()
        val noTokenClient = buildClient("https://gen-lang-client-0571508182.web.app", null, captured)
        noTokenClient.newCall(
            Request.Builder().url("https://gen-lang-client-0571508182.web.app/api/health").build()
        ).execute().close()
        assertNull(captured.last().header(HEADER_FIREBASE_APP_CHECK))

        val noBaseClient = buildClient("", "token", captured)
        noBaseClient.newCall(
            Request.Builder().url("https://gen-lang-client-0571508182.web.app/api/health").build()
        ).execute().close()
        assertNull(captured.last().header(HEADER_FIREBASE_APP_CHECK))
    }
}
