package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.HalalAuditAiService
import com.example.data.ai.HalalStatus
import com.example.data.ai.NutritionUiState
import com.example.data.ai.ScanResult
import com.example.data.ai.ScanUiState
import com.example.data.local.CartItemEntity
import com.example.data.local.CartRepository
import com.example.data.local.HalalScanDatabase
import com.example.data.remote.OpenFoodFactsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val TAG = "HalalScanViewModel"
private const val TAX_RATE = 0.16

data class CartFinancialSummary(
    val subtotalPkr: Int = 0,
    val expectedTaxPkr: Int = 0,
    val totalPkr: Int = 0,
    val totalItemCount: Int = 0
)

class HalalScanViewModel(application: Application) : AndroidViewModel(application) {

    private val cartRepository = CartRepository(
        HalalScanDatabase.getInstance(application).cartDao()
    )
    private val openFoodFactsRepository = OpenFoodFactsRepository()
    private val aiService = HalalAuditAiService()

    val cartItems: StateFlow<List<CartItemEntity>> = cartRepository.cartItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val cartSummary: StateFlow<CartFinancialSummary> = cartItems
        .map { items ->
            val subtotal = items.sumOf { it.pricePkr * it.quantity }
            val tax = (subtotal * TAX_RATE).roundToInt()
            val count = items.sumOf { it.quantity }
            CartFinancialSummary(
                subtotalPkr = subtotal,
                expectedTaxPkr = tax,
                totalPkr = subtotal + tax,
                totalItemCount = count
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CartFinancialSummary()
        )

    private val _scanUiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanUiState: StateFlow<ScanUiState> = _scanUiState.asStateFlow()

    private val _nutritionUiState = MutableStateFlow<NutritionUiState>(NutritionUiState.Idle)
    val nutritionUiState: StateFlow<NutritionUiState> = _nutritionUiState.asStateFlow()

    private val _capturedBitmap = MutableStateFlow<Bitmap?>(null)
    val capturedBitmap: StateFlow<Bitmap?> = _capturedBitmap.asStateFlow()

    private val _detectedBarcode = MutableStateFlow<String?>(null)
    val detectedBarcode: StateFlow<String?> = _detectedBarcode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _nutritionQuestion = MutableStateFlow("")
    val nutritionQuestion: StateFlow<String> = _nutritionQuestion.asStateFlow()

    private val _addedToCartNotice = MutableStateFlow<String?>(null)
    val addedToCartNotice: StateFlow<String?> = _addedToCartNotice.asStateFlow()

    private var lastOpenFoodFactsContext: String? = null

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun updateNutritionQuestion(value: String) {
        _nutritionQuestion.value = value
    }

    fun onBarcodeDetected(barcode: String) {
        if (barcode.isNotBlank() && _detectedBarcode.value != barcode) {
            _detectedBarcode.value = barcode
        }
    }

    fun clearCapturedPhoto() {
        _capturedBitmap.value = null
    }

    fun clearAddedNotice() {
        _addedToCartNotice.value = null
    }

    fun onPhotoCaptured(bitmap: Bitmap) {
        _capturedBitmap.value = bitmap
        inspectProduct()
    }

    fun onPhotoPicked(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            _scanUiState.value = ScanUiState.Loading("Preparing packaging photo…")
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeBitmapSafely(uri, contentResolver)
                }
                if (bitmap == null) {
                    _scanUiState.value = ScanUiState.Error("Could not read the selected image.")
                    return@launch
                }
                _capturedBitmap.value = bitmap
                inspectProduct()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode picked photo", e)
                _scanUiState.value = ScanUiState.Error("Unable to load selected photo.")
            }
        }
    }

    fun inspectBarcode(barcode: String) {
        _detectedBarcode.value = barcode
        _searchQuery.value = barcode
        inspectProduct(overrideBarcode = barcode)
    }

    fun inspectProduct(overrideBarcode: String? = null) {
        val bitmap = _capturedBitmap.value
        val rawQuery = _searchQuery.value.trim()
        val barcodeFromQuery = rawQuery.takeIf { it.matches(Regex("^\\d{6,14}$")) }
        val barcode = overrideBarcode ?: barcodeFromQuery ?: _detectedBarcode.value
        val productQuery = rawQuery.takeIf { it.isNotBlank() && it != barcode }
        val question = _nutritionQuestion.value.trim().takeIf { it.isNotBlank() }

        if (bitmap == null && barcode.isNullOrBlank() && productQuery.isNullOrBlank()) {
            _scanUiState.value = ScanUiState.Error(
                "Capture a packaging photo, upload an image, or enter a barcode or product name."
            )
            return
        }

        viewModelScope.launch {
            _addedToCartNotice.value = null
            _scanUiState.value = ScanUiState.Loading("Checking Open Food Facts & packaging…")
            if (question != null) {
                _nutritionUiState.value = NutritionUiState.Loading
            } else {
                _nutritionUiState.value = NutritionUiState.Idle
            }

            try {
                val offLookup = openFoodFactsRepository.lookup(
                    barcode = barcode,
                    searchQuery = productQuery
                )
                lastOpenFoodFactsContext = offLookup.contextJson

                _scanUiState.value = ScanUiState.Loading("Auditing ingredients & origin with Vision AI…")

                val result = aiService.inspectProduct(
                    bitmap = bitmap,
                    barcode = barcode,
                    searchQuery = productQuery,
                    openFoodFactsContext = offLookup.contextJson,
                    openFoodFactsMatched = offLookup.matched,
                    nutritionQuestion = question
                )

                _scanUiState.value = ScanUiState.Success(result)
                val answer = result.nutritionOrRecipeAnswer
                if (!answer.isNullOrBlank()) {
                    _nutritionUiState.value = NutritionUiState.Success(answer)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Product audit timed out", e)
                _scanUiState.value = ScanUiState.Error(
                    "Inspection timed out. Please check your connection and try again."
                )
                if (question != null) {
                    _nutritionUiState.value = NutritionUiState.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Halal audit failed", e)
                _scanUiState.value = ScanUiState.Error(
                    e.localizedMessage ?: "Could not verify product. Please ensure the front label or barcode is clearly visible."
                )
                if (question != null) {
                    _nutritionUiState.value = NutritionUiState.Idle
                }
            }
        }
    }

    fun askNutritionQuestion(questionOverride: String? = null) {
        val question = (questionOverride ?: _nutritionQuestion.value).trim()
        if (question.isBlank()) return
        _nutritionQuestion.value = question

        val currentState = _scanUiState.value
        if (currentState !is ScanUiState.Success) {
            if (_capturedBitmap.value != null || _searchQuery.value.isNotBlank() || !_detectedBarcode.value.isNullOrBlank()) {
                inspectProduct()
            } else {
                _nutritionUiState.value = NutritionUiState.Error(
                    "Scan a product or enter a product name first to ask nutrition or recipe questions."
                )
            }
            return
        }

        val inspectedProduct: ScanResult = currentState.result
        viewModelScope.launch {
            _nutritionUiState.value = NutritionUiState.Loading
            try {
                var latest = ""
                aiService.streamNutritionAnswer(
                    product = inspectedProduct,
                    openFoodFactsContext = lastOpenFoodFactsContext,
                    question = question
                ).collect { partial ->
                    latest = partial
                    _nutritionUiState.value = NutritionUiState.Streaming(partial)
                }
                if (latest.isNotBlank()) {
                    _nutritionUiState.value = NutritionUiState.Success(latest)
                } else {
                    _nutritionUiState.value = NutritionUiState.Error("No nutrition answer returned.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Nutrition Q&A timed out", e)
                _nutritionUiState.value = NutritionUiState.Error("Nutrition request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Nutrition Q&A failed", e)
                _nutritionUiState.value = NutritionUiState.Error(
                    e.localizedMessage ?: "Could not generate nutrition answer."
                )
            }
        }
    }

    fun addCurrentResultToHalalCart() {
        val state = _scanUiState.value
        if (state !is ScanUiState.Success) return
        val result = state.result
        if (result.status != HalalStatus.HALAL) return

        viewModelScope.launch {
            cartRepository.addVerifiedHalalItem(result)
            _addedToCartNotice.value = "${result.productName} added to Halal Cart"
        }
    }

    fun incrementCartItem(item: CartItemEntity) {
        viewModelScope.launch { cartRepository.incrementQuantity(item) }
    }

    fun decrementCartItem(item: CartItemEntity) {
        viewModelScope.launch { cartRepository.decrementOrRemove(item) }
    }

    fun removeCartItem(id: Long) {
        viewModelScope.launch { cartRepository.removeItem(id) }
    }

    fun clearCart() {
        viewModelScope.launch { cartRepository.clearCart() }
    }

    private fun decodeBitmapSafely(uri: Uri, resolver: ContentResolver): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > 1400) {
                    val scale = 1400f / maxDim
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }
}
