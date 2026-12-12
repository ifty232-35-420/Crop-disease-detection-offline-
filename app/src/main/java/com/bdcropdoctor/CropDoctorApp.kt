package com.bdcropdoctor

import android.app.Application
import com.bdcropdoctor.data.CropGuideRepository
import com.bdcropdoctor.data.DiseaseRepository
import com.bdcropdoctor.data.SeedRepository
import com.bdcropdoctor.data.WeatherRepository

class CropDoctorApp : Application() {
    val diseaseRepository: DiseaseRepository by lazy { DiseaseRepository(this) }
    val cropGuideRepository: CropGuideRepository by lazy { CropGuideRepository(this) }
    val weatherRepository: WeatherRepository by lazy { WeatherRepository(this) }
    val seedRepository: SeedRepository by lazy { SeedRepository(this) }
}
