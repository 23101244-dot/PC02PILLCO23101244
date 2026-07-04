package com.example.pc02pillco23101244

import retrofit2.http.GET
import retrofit2.http.Path

data class ExchangeRateResponse(
    val result: String,
    val base_code: String,
    val conversion_rates: Map<String, Double>
)

interface ExchangeRateApi {
    @GET("v6/9435a4c9242ea4a063a33ef3/latest/{base}")
    suspend fun getRates(@Path("base") base: String): ExchangeRateResponse
}