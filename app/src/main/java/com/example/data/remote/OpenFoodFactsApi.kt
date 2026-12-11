package com.example.data.remote

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

private const val TAG = "OpenFoodFactsApi"
private const val OFF_USER_AGENT = "HalalScan/1.0 (student-project@example.com)"
private const val OFF_FIELDS =
    "product_name,brands,origins,manufacturing_places,ingredients_text,additives_tags,nutriments,code"

interface OpenFoodFactsService {
    @GET("api/v3/product/{barcode}.json")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = OFF_FIELDS
    ): ResponseBody

    @GET("api/v2/search")
    suspend fun searchProducts(
        @Query("search_terms") searchTerms: String,
        @Query("page_size") pageSize: Int = 2,
        @Query("fields") fields: String = OFF_FIELDS
    ): ResponseBody
}

data class OpenFoodFactsLookup(
    val contextJson: String?,
    val matched: Boolean
)

class OpenFoodFactsRepository {
    private val service: OpenFoodFactsService by lazy {
        val userAgentInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", OFF_USER_AGENT)
                .build()
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(userAgentInterceptor)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        Retrofit.Builder()
            .baseUrl("https://world.openfoodfacts.org/")
            .client(client)
            .build()
            .create(OpenFoodFactsService::class.java)
    }

    suspend fun lookup(barcode: String?, searchQuery: String?): OpenFoodFactsLookup =
        withContext(Dispatchers.IO) {
            try {
                if (!barcode.isNullOrBlank()) {
                    val raw = service.getProductByBarcode(barcode.trim()).string()
                    val json = org.json.JSONObject(raw)
                    val product = json.optJSONObject("product")
                    if (product != null && product.length() > 0) {
                        return@withContext OpenFoodFactsLookup(
                            contextJson = "Open Food Facts Barcode Record: ${product.toString().take(3500)}",
                            matched = true
                        )
                    }
                }
                if (!searchQuery.isNullOrBlank()) {
                    val raw = service.searchProducts(searchQuery.trim()).string()
                    val json = org.json.JSONObject(raw)
                    val products = json.optJSONArray("products")
                    if (products != null && products.length() > 0) {
                        return@withContext OpenFoodFactsLookup(
                            contextJson = "Open Food Facts Search Matches: ${products.toString().take(3500)}",
                            matched = true
                        )
                    }
                }
                OpenFoodFactsLookup(contextJson = null, matched = false)
            } catch (e: Exception) {
                Log.w(TAG, "Open Food Facts lookup skipped or failed: ${e.message}")
                OpenFoodFactsLookup(contextJson = null, matched = false)
            }
        }
}
