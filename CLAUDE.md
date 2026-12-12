# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview
This is an Android application called "Crop Doctor" that helps users identify crop diseases using machine learning. It utilizes Jetpack Compose for the UI and TensorFlow Lite for on-device model inference.

## Architecture
- **UI Layer (`com.bdcropdoctor.ui`)**: Built with Jetpack Compose.
    - `MainViewModel.kt`: Manages primary UI state.
    - Screens: `HomeScreen`, `CameraScreen`, `ResultScreen`, `LibraryScreen`, `DiseaseDetailScreen`.
    - Components: Common UI elements are located in `components`.
- **Machine Learning Layer (`com.bdcropdoctor.ml`)**:
    - `CropDiseaseClassifier.kt`: Core logic for running the TensorFlow Lite model (`crop_disease_model.tflite`).
    - `Prediction.kt`: Data models for classification results.
- **Data Layer (`com.bdcropdoctor.data`)**:
    - `DiseaseRepository.kt`: Handles fetching and managing disease information from `app/src/main/assets/diseases.json`.
- **Utilities (`com.bdcropdoctor.util`)**:
    - `BitmapUtils.kt`: Helper functions for image manipulation and processing.

## Development Commands
Run these from the project root:

### Build & Setup
- **Build Debug APK**: `./gradlew assembleDebug`
- **Install Debug APK**: `./gradlew installDebug`
- **Clean Build**: `./gradlew clean`

### Testing & Linting
- **Run All Tests**: `./gradlew test`
- **Run Specific Test**: `./gradlew test --tests <TestClassName>`
- **Run Lint**: `./gradlew lint`

## Key Resources
- **ML Model**: `app/src/main/assets/crop_disease_model.tflite`
- **Disease Metadata**: `app/src/main/assets/diseases.json`
- **Labels**: `app/src/main/assets/labels.txt`
