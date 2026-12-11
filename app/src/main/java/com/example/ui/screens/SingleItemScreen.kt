package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ai.HalalStatus
import com.example.data.ai.NutritionPrompts
import com.example.data.ai.NutritionUiState
import com.example.data.ai.ScanResult
import com.example.data.ai.ScanUiState
import com.example.ui.components.CameraCaptureController
import com.example.ui.components.CameraScannerViewfinder
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldSealSoft
import com.example.ui.theme.HaramBorder
import com.example.ui.theme.HaramContainer
import com.example.ui.theme.HaramCrimson
import com.example.ui.theme.HaramCrimsonBright
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun SingleItemScreen(
    scanUiState: ScanUiState,
    nutritionUiState: NutritionUiState,
    capturedBitmap: Bitmap?,
    detectedBarcode: String?,
    searchQuery: String,
    nutritionQuestion: String,
    cartItemCount: Int,
    addedToCartNotice: String?,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNutritionQuestionChange: (String) -> Unit,
    onBarcodeDetected: (String) -> Unit,
    onInspectBarcode: (String) -> Unit,
    onPhotoCaptured: (Bitmap) -> Unit,
    onPhotoPicked: (android.net.Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onInspectSubmit: () -> Unit,
    onAskNutrition: (String?) -> Unit,
    onAddToHalalCart: () -> Unit,
    onDismissNotice: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val captureController = remember { CameraCaptureController() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraErrorMessage by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoPicked(uri)
        }
    }

    // Cycling Nutrition & Recipe placeholder every 3.5 seconds (Zero Halal questions)
    var promptIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3500L)
            promptIdx = (promptIdx + 1) % NutritionPrompts.cyclingPrompts.size
        }
    }

    LaunchedEffect(addedToCartNotice) {
        if (addedToCartNotice != null) {
            snackbarHostState.showSnackbar(addedToCartNotice)
            onDismissNotice()
        }
    }

    LaunchedEffect(cameraErrorMessage) {
        val msg = cameraErrorMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            cameraErrorMessage = null
        }
    }

    Scaffold(
        containerColor = ObsidianBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("inspector_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.scanner_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }

                Surface(
                    onClick = onOpenCart,
                    shape = CircleShape,
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("inspector_cart_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = stringResource(R.string.action_cart),
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = cartItemCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Live Rear-Camera Viewfinder + ML Kit Barcode Scanner
                CameraScannerViewfinder(
                    hasCameraPermission = hasCameraPermission,
                    detectedBarcode = detectedBarcode,
                    captureController = captureController,
                    onRequestCameraPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onBarcodeDetected = onBarcodeDetected,
                    onInspectDetectedBarcode = onInspectBarcode,
                    onPhotoCaptured = onPhotoCaptured,
                    onCaptureError = { err -> cameraErrorMessage = err }
                )

                // 2. Capture & Photo Upload Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            if (hasCameraPermission) {
                                captureController.capture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("capture_photo_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF021F14)
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Camera,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.capture_photo),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("upload_photo_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, EmeraldBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianSurface,
                            contentColor = EmeraldBright
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.upload_photo),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Captured / Selected Packaging Preview Pill
                AnimatedVisibility(visible = capturedBitmap != null) {
                    capturedBitmap?.let { bmp ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianSurfaceElevated,
                            border = BorderStroke(1.dp, EmeraldBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Captured packaging photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Packaging Image Ready",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${bmp.width}×${bmp.height}px • Direct Vision Inspection",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = onClearPhoto,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear photo",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Barcode / Product Name Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_hint),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = TextMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = EmeraldBright
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                onInspectSubmit()
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = EmeraldBorder,
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onInspectSubmit()
                        },
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("inspect_search_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldBright
                        ),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = stringResource(R.string.scan_action),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // 4. Cycling Nutrition & Recipe "Ask AI" Bar (Zero Halal questions)
                CyclingNutritionAskAiBar(
                    currentPromptIndex = promptIdx,
                    questionText = nutritionQuestion,
                    onQuestionChange = onNutritionQuestionChange,
                    onAskClick = {
                        focusManager.clearFocus()
                        onAskNutrition(null)
                    },
                    onQuickChipClick = { prompt ->
                        focusManager.clearFocus()
                        onAskNutrition(prompt)
                    }
                )

                // 5. Scan Status / Verdict / Causative Ingredient / Nutrition Card
                when (scanUiState) {
                    is ScanUiState.Idle -> {
                        EmptyInspectorHintCard()
                    }
                    is ScanUiState.Loading -> {
                        LoadingInspectionCard(stageMessage = scanUiState.stageMessage)
                    }
                    is ScanUiState.Error -> {
                        ErrorInspectionCard(message = scanUiState.message)
                    }
                    is ScanUiState.Success -> {
                        ScanResultCard(
                            result = scanUiState.result,
                            nutritionUiState = nutritionUiState,
                            onAddToHalalCart = onAddToHalalCart
                        )
                    }
                }

                // If user asked nutrition before scanning and got a gentle error notice
                if (scanUiState !is ScanUiState.Success && nutritionUiState is NutritionUiState.Error) {
                    NutritionAnswerCard(nutritionUiState = nutritionUiState)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CyclingNutritionAskAiBar(
    currentPromptIndex: Int,
    questionText: String,
    onQuestionChange: (String) -> Unit,
    onAskClick: () -> Unit,
    onQuickChipClick: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, EmeraldBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GoldSealSoft,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.ask_ai_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = onQuestionChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nutrition_question_input"),
                    placeholder = {
                        AnimatedContent(
                            targetState = NutritionPrompts.cyclingPrompts[currentPromptIndex],
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "cyclingNutritionPlaceholder"
                        ) { prompt ->
                            Text(
                                text = prompt,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onAskClick() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = EmeraldBorder,
                        focusedContainerColor = ObsidianBackground,
                        unfocusedContainerColor = ObsidianBackground,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                IconButton(
                    onClick = onAskClick,
                    modifier = Modifier
                        .size(48.dp)
                        .background(EmeraldContainer, RoundedCornerShape(12.dp))
                        .testTag("ask_nutrition_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Ask Nutrition AI",
                        tint = EmeraldBright
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chipLabels = listOf(
                    "Calories & sugar" to NutritionPrompts.cyclingPrompts[0],
                    "Healthy recipe/swap" to NutritionPrompts.cyclingPrompts[1],
                    "Protein & processing" to NutritionPrompts.cyclingPrompts[2]
                )
                chipLabels.forEachIndexed { idx, (label, fullPrompt) ->
                    SuggestionChip(
                        onClick = { onQuickChipClick(fullPrompt) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = ObsidianSurfaceElevated,
                            labelColor = EmeraldOnContainer
                        ),
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.testTag("nutrition_chip_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyInspectorHintCard() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Variant-Aware Halal Verification",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldBright
            )
            Text(
                text = "Point your camera at packaging or a barcode, upload a photo, or search by product name. HalalScan checks exact manufacturer origin and formulation (such as US vs. German packs) before allowing items into your cart.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun LoadingInspectionCard(stageMessage: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                color = EmeraldBright,
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Inspecting Product…",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stageMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ErrorInspectionCard(message: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = HaramContainer,
        border = BorderStroke(1.dp, HaramBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = HaramCrimsonBright,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        }
    }
}

@Composable
private fun ScanResultCard(
    result: ScanResult,
    nutritionUiState: NutritionUiState,
    onAddToHalalCart: () -> Unit
) {
    val isHalal = result.status == HalalStatus.HALAL
    val badgeBg = if (isHalal) EmeraldContainer else HaramContainer
    val badgeBorder = if (isHalal) EmeraldPrimary else HaramCrimson
    val badgeTextColor = if (isHalal) EmeraldBright else HaramCrimsonBright

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceElevated),
        border = BorderStroke(1.5.dp, badgeBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Verdict Badge + Estimated PKR Price + OFF Verified Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    border = BorderStroke(1.2.dp, badgeBorder),
                    modifier = Modifier.testTag("verdict_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isHalal) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                            contentDescription = if (isHalal) "Halal" else "Haram",
                            tint = badgeTextColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHalal) stringResource(R.string.verdict_halal) else stringResource(R.string.verdict_haram),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = badgeTextColor
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (result.openFoodFactsMatched) {
                        Surface(
                            shape = CircleShape,
                            color = GoldContainer,
                            border = BorderStroke(1.dp, GoldSealSoft.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Open Food Facts matched",
                                    tint = GoldSealSoft,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OFF DB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldSealSoft
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, EmeraldBorder)
                    ) {
                        Text(
                            text = "Rs. ${result.estimatedPricePkr}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Product Identity & Exact Packaging Variant
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = result.productName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = result.brandAndManufacturer,
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldBright
                )
                Text(
                    text = "Variant & Origin: ${result.packageVariantAndOrigin}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Exact Causative Ingredient Box
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isHalal) ObsidianSurface else HaramContainer.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, if (isHalal) EmeraldBorder else HaramBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isHalal) "PRIMARY SAFE INGREDIENT" else "CAUSATIVE HARAM INGREDIENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTextColor
                    )
                    Text(
                        text = result.causativeIngredient,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = result.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Nutrition & Recipe AI Answer Card
            if (nutritionUiState !is NutritionUiState.Idle) {
                NutritionAnswerCard(nutritionUiState = nutritionUiState)
            }

            // Add to Halal Cart Button (Enabled ONLY when HALAL)
            if (isHalal) {
                Button(
                    onClick = onAddToHalalCart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("add_to_halal_cart_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color(0xFF021F14)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.add_to_halal_cart),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("blocked_haram_cart_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = HaramContainer,
                    border = BorderStroke(1.dp, HaramBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = HaramCrimsonBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.blocked_haram_cart),
                            style = MaterialTheme.typography.labelLarge,
                            color = HaramCrimsonBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionAnswerCard(
    nutritionUiState: NutritionUiState
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianBackground,
        border = BorderStroke(1.dp, GoldSealSoft.copy(alpha = 0.45f)),
        modifier = Modifier.testTag("nutrition_ai_answer_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = GoldSealSoft,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nutrition & Recipe AI Answer",
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldSealSoft
                )
            }

            when (nutritionUiState) {
                is NutritionUiState.Idle -> Unit
                is NutritionUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = GoldSealSoft,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Analyzing nutrition & recipes…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                is NutritionUiState.Streaming -> {
                    Text(
                        text = nutritionUiState.partialAnswer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
                is NutritionUiState.Success -> {
                    Text(
                        text = nutritionUiState.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
                is NutritionUiState.Error -> {
                    Text(
                        text = nutritionUiState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = HaramCrimsonBright
                    )
                }
            }
        }
    }
}
