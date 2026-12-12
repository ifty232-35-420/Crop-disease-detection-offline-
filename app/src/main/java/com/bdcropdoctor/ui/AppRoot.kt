package com.bdcropdoctor.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bdcropdoctor.R
import com.bdcropdoctor.ml.SpeechState
import com.bdcropdoctor.ui.screens.CameraScreen
import com.bdcropdoctor.ui.screens.CatalogScreen
import com.bdcropdoctor.ui.screens.CropChoiceScreen
import com.bdcropdoctor.ui.screens.DiseaseDetailScreen
import com.bdcropdoctor.ui.screens.HomeScreen
import com.bdcropdoctor.ui.screens.LibraryScreen
import com.bdcropdoctor.ui.screens.PlantingScreen
import com.bdcropdoctor.ui.screens.PlantingSetupScreen
import com.bdcropdoctor.ui.screens.ResultScreen
import com.bdcropdoctor.ui.screens.ShopScreen

@Composable
fun AppRoot(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val bengali = state.bengali
    val strings = rememberAppStrings(bengali)
    val seedCatalog = viewModel.seedCatalog()

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onGalleryImage(uri)
    }

    BackHandler(enabled = state.screen != Screen.Home) {
        viewModel.back()
    }

    CompositionLocalProvider(LocalStrings provides strings) {
        when (val screen = state.screen) {
            Screen.Home -> HomeScreen(
                modelReady = state.modelReady,
                diseaseCount = viewModel.diseases().size,
                season = state.season,
                recommendedPlantingCount = viewModel.recommendedPlantingCount(),
                seedCropCount = seedCatalog.crops.size,
                seedVariantCount = seedCatalog.totalVariants(),
                seedHotline = seedCatalog.localizedPhone(bengali),
                bengali = bengali,
                onToggleLanguage = { viewModel.setBengali(!bengali) },
                onScan = viewModel::openCamera,
                onGallery = {
                    galleryLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onLibrary = viewModel::openLibrary,
                onPlanting = viewModel::openPlanting,
                onBuySeeds = viewModel::openSeedShop
            )

            Screen.Camera -> CameraScreen(
                onCaptured = viewModel::onPhotoTaken,
                onClose = viewModel::back
            )

            Screen.CropChoice -> CropChoiceScreen(
                bitmap = state.image,
                bengali = bengali,
                onBack = viewModel::back,
                onAutoDetect = { viewModel.chooseCrop(null) },
                onCropSelected = viewModel::chooseCrop
            )

            Screen.Result -> ResultScreen(
                state = state,
                bengali = bengali,
                onBack = viewModel::back,
                onScanAgain = viewModel::openCamera,
                onSelectCrop = viewModel::selectCrop,
                onSpeak = { viewModel.speakTreatment(bengali) },
                onStopSpeech = viewModel::stopSpeech,
                onClearSpeech = viewModel::clearSpeechState,
                onRefreshWeather = viewModel::refreshWeather,
                onWeatherChip = viewModel::setWeatherChip,
                onToggleLanguage = { viewModel.setBengali(!bengali) }
            )

            Screen.Library -> LibraryScreen(
                bengali = bengali,
                diseases = viewModel.diseases(),
                onSearch = viewModel::search,
                onSelect = viewModel::openDetail,
                onBack = viewModel::back
            )

            Screen.Planting -> PlantingScreen(
                guides = viewModel.plantingGuides(),
                season = state.season,
                bengali = bengali,
                onBack = viewModel::back,
                onOpenCrop = viewModel::openPlantingSetup,
                onToggleLanguage = { viewModel.setBengali(!bengali) }
            )

            is Screen.PlantingSetup -> PlantingSetupScreen(
                guide = viewModel.plantingFor(screen.crop),
                season = state.season,
                bengali = bengali,
                speaking = state.speechState == SpeechState.Speaking,
                onBack = viewModel::back,
                onSpeak = { viewModel.speakPlanting(screen.crop, bengali) },
                onStopSpeech = viewModel::stopSpeech,
                onToggleLanguage = { viewModel.setBengali(!bengali) }
            )

            Screen.SeedShop -> ShopScreen(
                catalog = seedCatalog,
                season = state.season,
                bengali = bengali,
                onBack = viewModel::back,
                onOpenCrop = viewModel::openSeedCrop,
                onToggleLanguage = { viewModel.setBengali(!bengali) }
            )

            is Screen.SeedCrop -> CatalogScreen(
                crop = seedCatalog.cropFor(screen.crop),
                catalog = seedCatalog,
                bengali = bengali,
                onBack = viewModel::back,
                onToggleLanguage = { viewModel.setBengali(!bengali) }
            )

            is Screen.Detail -> DiseaseDetailScreen(
                disease = viewModel.disease(screen.id),
                bengali = bengali,
                onBack = viewModel::back
            )
        }

        if (state.error != null) {
            AlertDialog(
                onDismissRequest = viewModel::clearError,
                title = { Text(stringResource(R.string.image_load_failed)) },
                confirmButton = {
                    TextButton(onClick = viewModel::clearError) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            )
        }
    }
}
