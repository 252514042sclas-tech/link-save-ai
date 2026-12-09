package com.example.linksaveai.data

import android.util.Log
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val TAG = "LinkSafeApi"

    /**
     * Candidate host endpoints in order of preference:
     * 1. 172.23.176.196:80 (Host PC LAN IP - connects directly and instantly in Android Emulator)
     * 2. 127.0.0.1:8080 (ADB Reverse tunnel to host Port 80)
     * 3. 127.0.0.1:80 (ADB Reverse port 80)
     * 4. 10.0.2.2:80 (Standard Android Emulator QEMU gateway)
     */
    private val candidateHosts = listOf(
        Pair("172.23.176.196", 80),
        Pair("127.0.0.1", 8080),
        Pair("127.0.0.1", 80),
        Pair("10.0.2.2", 80)
    )

    private const val BASE_URL = "http://172.23.176.196/linksafe_api/"
    @Volatile
    private var activeHostIndex = 0
    @Volatile
    private var authToken: String? = null

    fun setAuthToken(token: String?) {
        authToken = token
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    return try {
                        val addresses = Dns.SYSTEM.lookup(hostname)
                        val ipv4 = addresses.filterIsInstance<Inet4Address>()
                        if (ipv4.isNotEmpty()) ipv4 else addresses
                    } catch (e: Exception) {
                        Dns.SYSTEM.lookup(hostname)
                    }
                }
            })
            // Intelligent Multi-Host Failover Interceptor:
            // Tries active host first, seamlessly falls back through candidate hosts,
            // and locks into whichever host responds with 200/400/401/etc.
            .addInterceptor { chain ->
                val originalRequest = chain.request()
                val requestBuilder = originalRequest.newBuilder()
                    .addHeader("Accept", "application/json")
                    .addHeader("Content-Type", "application/json")

                val token = authToken ?: SessionManager.getToken()
                token?.let {
                    requestBuilder.addHeader("Authorization", "Bearer $it")
                }

                val userId = SessionManager.getUserId()
                if (userId > 0) {
                    requestBuilder.addHeader("X-User-Id", userId.toString())
                }

                val finalRequest = requestBuilder.build()

                // If user configured a strict HTTPS server URL (e.g. production PHP API domain),
                // route exclusively over HTTPS without cleartext fallback.
                val customHttps = MonitoringPreferences.getCustomServerHttpsUrl()
                if (!customHttps.isNullOrBlank() && customHttps.startsWith("https://", ignoreCase = true)) {
                    val parsedCustom = HttpUrl.parse(customHttps.trimEnd('/') + "/")
                    if (parsedCustom != null) {
                        val rewrittenUrl = finalRequest.url().newBuilder()
                            .scheme("https")
                            .host(parsedCustom.host())
                            .port(parsedCustom.port())
                            .build()
                        val httpsRequest = finalRequest.newBuilder().url(rewrittenUrl).build()
                        return@addInterceptor chain.proceed(httpsRequest)
                    }
                }

                val startIndex = activeHostIndex
                var lastException: IOException? = null

                for (offset in candidateHosts.indices) {
                    val currentIndex = (startIndex + offset) % candidateHosts.size
                    val (targetHost, targetPort) = candidateHosts[currentIndex]

                    val targetUrl = finalRequest.url().newBuilder()
                        .host(targetHost)
                        .port(targetPort)
                        .build()

                    val targetRequest = finalRequest.newBuilder()
                        .url(targetUrl)
                        .build()

                    Log.d(TAG, "--> [Endpoint $currentIndex] ${targetRequest.method()} ${targetRequest.url()}")

                    try {
                        val response = chain.proceed(targetRequest)
                        Log.d(TAG, "<-- [Endpoint $currentIndex SUCCESS] ${response.code()} ${response.message()}")
                        // Update active host index so subsequent requests connect immediately without failover delay
                        activeHostIndex = currentIndex
                        return@addInterceptor response
                    } catch (e: IOException) {
                        Log.w(TAG, "Endpoint failed ($targetHost:$targetPort): ${e.message}")
                        lastException = e
                    }
                }

                // If all candidate endpoints failed:
                throw lastException ?: IOException("Could not connect to LinkSafe AI backend. Please verify XAMPP Apache is running.")
            }
            .build()
    }

    @Volatile
    private var _apiService: ApiService? = null

    val apiService: ApiService
        get() = _apiService ?: synchronized(this) {
            _apiService ?: Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
                .also { _apiService = it }
        }
}
