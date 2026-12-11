package com.example.data.ai

enum class HalalStatus {
    HALAL,
    HARAM
}

data class ScanResult(
    val productName: String,
    val brandAndManufacturer: String,
    val packageVariantAndOrigin: String,
    val status: HalalStatus,
    val causativeIngredient: String,
    val explanation: String,
    val estimatedPricePkr: Int,
    val nutritionOrRecipeAnswer: String?,
    val openFoodFactsMatched: Boolean,
    val barcode: String?
)

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Loading(val stageMessage: String) : ScanUiState
    data class Success(val result: ScanResult) : ScanUiState
    data class Error(val message: String) : ScanUiState
}

sealed interface NutritionUiState {
    data object Idle : NutritionUiState
    data object Loading : NutritionUiState
    data class Streaming(val partialAnswer: String) : NutritionUiState
    data class Success(val answer: String) : NutritionUiState
    data class Error(val message: String) : NutritionUiState
}

object NutritionPrompts {
    val cyclingPrompts = listOf(
        "How many calories and grams of sugar are per serving?",
        "Suggest a healthy recipe or swap using this item...",
        "Is this high in protein or ultra-processed?"
    )
}
