package com.smartdiet.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartdiet.app.ai.MediaHelper
import com.smartdiet.app.data.RecipeEntity
import com.smartdiet.app.ui.MainViewModel
import com.smartdiet.app.ui.screens.*
import com.smartdiet.app.ui.theme.BrandColors
import com.smartdiet.app.ui.theme.SmartDietTheme
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    WEEK("Settimana", Icons.Rounded.CalendarMonth),
    LIST("Lista", Icons.Rounded.ShoppingCart),
    RECIPES("Ricette", Icons.Rounded.RestaurantMenu),
    AI("AI", Icons.Rounded.AutoAwesome),
    PROFILE("Profilo", Icons.Rounded.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SmartDietTheme {
                SmartDietRoot()
            }
        }
    }
}

@Composable
private fun SmartDietRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableStateOf(AppTab.WEEK) }
    var openRecipeDetail by remember { mutableStateOf<RecipeEntity?>(null) }

    var pendingCameraTarget by remember { mutableStateOf<ScanTarget?>(null) }
    var pendingGalleryTarget by remember { mutableStateOf<ScanTarget?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(Unit) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val target = pendingCameraTarget
        if (success && uri != null && target != null) {
            currentTab = AppTab.AI
            when (target) {
                ScanTarget.FRIDGE -> vm.analyzeFridgeImage(uri)
                ScanTarget.RECEIPT -> vm.analyzeReceiptImage(uri)
                ScanTarget.FLYER -> vm.analyzeFlyerImage(uri)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = MediaHelper.createCameraImageUri(context)
            pendingCameraUri = uri
            runCatching { takePictureLauncher.launch(uri) }
                .onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Fotocamera non disponibile sul dispositivo.") }
                }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Permesso fotocamera negato: puoi usare la Galleria.") }
        }
    }

    fun startCamera(target: ScanTarget) {
        pendingCameraTarget = target
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val uri = MediaHelper.createCameraImageUri(context)
            pendingCameraUri = uri
            runCatching { takePictureLauncher.launch(uri) }
                .onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Impossibile aprire la fotocamera.") }
                }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = pendingGalleryTarget
        if (uri != null && target != null) {
            currentTab = AppTab.AI
            when (target) {
                ScanTarget.FRIDGE -> vm.analyzeFridgeImage(uri)
                ScanTarget.RECEIPT -> vm.analyzeReceiptImage(uri)
                ScanTarget.FLYER -> vm.analyzeFlyerImage(uri)
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            currentTab = AppTab.AI
            vm.prepareFlyerPdf(uri)
        }
    }

    val pdfFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            currentTab = AppTab.AI
            vm.prepareFlyerPdf(uri)
        }
    }

    fun startFlyerPdfPick() {
        try {
            pdfPickerLauncher.launch(arrayOf("application/pdf"))
        } catch (_: ActivityNotFoundException) {
            try {
                pdfFallbackLauncher.launch("application/pdf")
            } catch (_: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Selettore file PDF disattivato su questo telefono: usa Foto o Galleria del volantino.")
                }
            }
        }
    }

    if (!state.initialized) {
        Surface(modifier = Modifier.fillMaxSize(), color = BrandColors.Obsidian) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = BrandColors.Emerald)
                    Spacer(Modifier.height(12.dp))
                    Text("Preparazione SmartDiet...", color = BrandColors.TextMuted)
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = BrandColors.Obsidian,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = BrandColors.SurfaceDark) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = BrandColors.Emerald,
                            selectedTextColor = BrandColors.Emerald,
                            indicatorColor = BrandColors.EmeraldSoft,
                            unselectedIconColor = BrandColors.TextMuted,
                            unselectedTextColor = BrandColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentTab) {
                AppTab.WEEK -> WeekScreen(
                    state = state,
                    onRegenerate = { vm.regenerateWeek() },
                    onSelectStore = { vm.selectSupermarket(it) },
                    onSwapMeal = { mp, newId -> vm.swapMeal(mp, newId) },
                    onToggleCooked = { vm.toggleMealCooked(it) },
                    onOpenRecipe = { rec ->
                        openRecipeDetail = rec
                        currentTab = AppTab.RECIPES
                    },
                    onGoToAi = { currentTab = AppTab.AI }
                )
                AppTab.LIST -> ListScreen(
                    state = state,
                    onToggleChecked = { vm.toggleShoppingChecked(it) },
                    onUpdatePrice = { item, p -> vm.updateShoppingPrice(item, p) },
                    onAddManual = { n, q, u, a, p -> vm.addManualShoppingItem(n, q, u, a, p) },
                    onDeleteItem = { vm.deleteShoppingItem(it) },
                    onRebuild = { vm.rebuildShoppingList() },
                    onClearChecked = { vm.clearCheckedShoppingItems() }
                )
                AppTab.RECIPES -> RecipesScreen(
                    state = state,
                    selectedRecipeToOpen = openRecipeDetail,
                    onSelectRecipe = { openRecipeDetail = it },
                    onToggleFavorite = { vm.toggleFavoriteRecipe(it) },
                    onClearFilterOverride = { vm.setRecipeFilterOverride(null) },
                    onAddRecipe = { t, c, m, a, d, al, ing, st ->
                        vm.addCustomRecipe(t, c, m, a, d, al, ing, st)
                    },
                    onDeleteRecipe = { vm.deleteRecipe(it) }
                )
                AppTab.AI -> AiHubScreen(
                    state = state,
                    onLaunchCamera = { startCamera(it) },
                    onLaunchGallery = { target ->
                        pendingGalleryTarget = target
                        runCatching {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Galleria non disponibile.") }
                        }
                    },
                    onLaunchFlyerPdf = { startFlyerPdfPick() },
                    onResetAiState = { vm.resetAiState() },
                    onUpdateFridgePreview = { vm.updateFridgePreview(it) },
                    onConfirmFridge = { vm.confirmFridgeScan(it) },
                    onUpdateReceiptPreview = { vm.updateReceiptPreview(it) },
                    onConfirmReceipt = { vm.confirmReceiptScan(it) },
                    onUpdateFlyerPreview = { vm.updateFlyerPreview(it) },
                    onConfirmFlyer = { res, repl -> vm.confirmFlyerScan(res, repl) },
                    onTogglePdfPage = { vm.toggleFlyerPdfPage(it) },
                    onAnalyzePdfPages = { uri, pages -> vm.analyzeSelectedFlyerPdfPages(uri, pages) },
                    onAddManualPantry = { n, q, a, u -> vm.addManualPantryItem(n, q, a, u) },
                    onDeletePantry = { vm.deletePantryItem(it) },
                    onClearPantry = { vm.clearPantry() },
                    onDeleteDeal = { vm.deleteFlyerDeal(it) },
                    onClearDeals = { vm.clearAllDeals() },
                    onDeleteReceipt = { vm.deleteReceipt(it) },
                    onSearchNutrition = { vm.searchNutrition(it) },
                    onGoToRecipesFromFridge = {
                        vm.setRecipeFilterOverride("Dal frigo")
                        currentTab = AppTab.RECIPES
                    },
                    onGoToAiSettings = { currentTab = AppTab.PROFILE }
                )
                AppTab.PROFILE -> ProfileScreen(
                    state = state,
                    onSelectStore = { vm.selectSupermarket(it) },
                    onSaveStore = { vm.addOrUpdateSupermarket(it) },
                    onDeleteStore = { vm.deleteSupermarket(it) },
                    onSaveMember = { vm.saveHouseholdMember(it) },
                    onDeleteMember = { vm.deleteHouseholdMember(it) },
                    onSaveKitchenPrefs = { b, m, l, d, days, apps ->
                        vm.saveKitchenPrefs(b, m, l, d, days, apps)
                    },
                    onSaveAiConfig = { p, gM, aM, k -> vm.saveAiConfig(p, gM, aM, k) },
                    onClearAiKey = { vm.clearAiKey(it) },
                    onTestAiConnection = { p, m, k -> vm.testAiConnection(p, m, k) },
                    onReadApiKey = { vm.readDecryptedApiKey(it) },
                    onUpdateManualPrice = { iId, sId, p -> vm.updateManualStorePrice(iId, sId, p) }
                )
            }
        }
    }
}
