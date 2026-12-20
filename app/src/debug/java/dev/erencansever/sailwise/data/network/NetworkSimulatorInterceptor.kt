package dev.erencansever.sailwise.data.network

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Debug-only: adds latency and random failures so loading and error states can be
 * seen and tested against a fast, always-up static API. Not compiled into release builds.
 */
@Singleton
class NetworkSimulatorInterceptor @Inject constructor() : Interceptor {

    @Volatile var latencyMillis: Long = 600

    /** 0.0 = never fail, 1.0 = always fail. */
    @Volatile var failureRate: Double = 0.0

    override fun intercept(chain: Interceptor.Chain): Response {
        if (latencyMillis > 0) Thread.sleep(latencyMillis)
        if (Random.nextDouble() < failureRate) throw IOException("Simulated network failure")
        return chain.proceed(chain.request())
    }
}
