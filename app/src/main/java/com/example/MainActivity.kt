package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.ui.HalalScanViewModel
import com.example.ui.screens.CartScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SingleItemScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.HalalScanTheme

private const val ROUTE_SPLASH = "splash"
private const val ROUTE_HOME = "home"
private const val ROUTE_SINGLE_ITEM = "single_item"
private const val ROUTE_CART = "cart"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#07130E")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#07130E"))
        )

        // STEP 2: Render HalalScan UI
        setContent {
            HalalScanTheme {
                HalalScanApp()
            }
        }
    }
}

@Composable
fun HalalScanApp(
    viewModel: HalalScanViewModel = viewModel()
) {
    val navController = rememberNavController()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartSummary by viewModel.cartSummary.collectAsStateWithLifecycle()
    val scanUiState by viewModel.scanUiState.collectAsStateWithLifecycle()
    val nutritionUiState by viewModel.nutritionUiState.collectAsStateWithLifecycle()
    val capturedBitmap by viewModel.capturedBitmap.collectAsStateWithLifecycle()
    val detectedBarcode by viewModel.detectedBarcode.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val nutritionQuestion by viewModel.nutritionQuestion.collectAsStateWithLifecycle()
    val addedToCartNotice by viewModel.addedToCartNotice.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_SPLASH,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(ROUTE_SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_SPLASH) { inclusive = true }
                    }
                }
            )
        }

        composable(ROUTE_HOME) {
            HomeScreen(
                cartItemCount = cartSummary.totalItemCount,
                cartTotalPkr = cartSummary.totalPkr,
                onOpenSingleItem = {
                    navController.navigate(ROUTE_SINGLE_ITEM)
                },
                onOpenCart = {
                    navController.navigate(ROUTE_CART)
                }
            )
        }

        composable(ROUTE_SINGLE_ITEM) {
            val contentResolver = androidx.compose.ui.platform.LocalContext.current.contentResolver
            SingleItemScreen(
                scanUiState = scanUiState,
                nutritionUiState = nutritionUiState,
                capturedBitmap = capturedBitmap,
                detectedBarcode = detectedBarcode,
                searchQuery = searchQuery,
                nutritionQuestion = nutritionQuestion,
                cartItemCount = cartSummary.totalItemCount,
                addedToCartNotice = addedToCartNotice,
                onBack = { navController.popBackStack() },
                onOpenCart = { navController.navigate(ROUTE_CART) },
                onSearchQueryChange = viewModel::updateSearchQuery,
                onNutritionQuestionChange = viewModel::updateNutritionQuestion,
                onBarcodeDetected = viewModel::onBarcodeDetected,
                onInspectBarcode = viewModel::inspectBarcode,
                onPhotoCaptured = viewModel::onPhotoCaptured,
                onPhotoPicked = { uri -> viewModel.onPhotoPicked(uri, contentResolver) },
                onClearPhoto = viewModel::clearCapturedPhoto,
                onInspectSubmit = { viewModel.inspectProduct() },
                onAskNutrition = viewModel::askNutritionQuestion,
                onAddToHalalCart = viewModel::addCurrentResultToHalalCart,
                onDismissNotice = viewModel::clearAddedNotice
            )
        }

        composable(ROUTE_CART) {
            CartScreen(
                cartItems = cartItems,
                summary = cartSummary,
                onBack = { navController.popBackStack() },
                onGoToScanner = {
                    navController.navigate(ROUTE_SINGLE_ITEM) {
                        popUpTo(ROUTE_HOME)
                    }
                },
                onIncrement = viewModel::incrementCartItem,
                onDecrement = viewModel::decrementCartItem,
                onRemove = viewModel::removeCartItem,
                onClearCart = viewModel::clearCart
            )
        }
    }
}
