package com.bdcropdoctor.data

import android.content.Context
import org.json.JSONArray

/**
 * Structured, actionable treatment plan for one disease class.
 * All fields are stored in English and Bangla so the result screen and the
 * text-to-speech narration can switch language without reloading assets.
 */
data class BriefTreatment(
    val id: String,
    val symptoms: String,
    val symptomsBn: String,
    val cause: String,
    val causeBn: String,
    val cultural: String,
    val culturalBn: String,
    val chemical: String,
    val chemicalBn: String,
    val prevention: String,
    val preventionBn: String
) {
    fun localizedSymptoms(bengali: Boolean): String = if (bengali) symptomsBn else symptoms

    fun localizedCause(bengali: Boolean): String = if (bengali) causeBn else cause

    fun localizedCultural(bengali: Boolean): String = if (bengali) culturalBn else cultural

    fun localizedChemical(bengali: Boolean): String = if (bengali) chemicalBn else chemical

    fun localizedPrevention(bengali: Boolean): String = if (bengali) preventionBn else prevention

    fun localizedNarration(bengali: Boolean): String = buildNarration(
        bengali = bengali,
        symptoms = localizedSymptoms(bengali),
        cause = localizedCause(bengali),
        cultural = localizedCultural(bengali),
        chemical = localizedChemical(bengali),
        prevention = localizedPrevention(bengali)
    )
}

/** Season guidance for one crop, keyed by rabi / kharif1 / kharif2. */
data class SeasonGuide(
    val status: String,
    val window: String,
    val windowBn: String,
    val care: String,
    val careBn: String,
    val risk: String,
    val riskBn: String
) {
    fun localizedWindow(bengali: Boolean): String = if (bengali) windowBn else window

    fun localizedCare(bengali: Boolean): String = if (bengali) careBn else care

    fun localizedRisk(bengali: Boolean): String = if (bengali) riskBn else risk

    /** ideal / moderate / off */
    fun isIdeal(): Boolean = status.equals("ideal", ignoreCase = true)

    fun isOff(): Boolean = status.equals("off", ignoreCase = true)
}

data class PlantingGuide(
    val crop: String,
    val cropBn: String,
    val bestSeason: String,
    val bestSeasonBn: String,
    val seasons: Map<String, SeasonGuide>,
    val setup: PlantingSetup? = null
) {
    fun localizedCrop(bengali: Boolean): String = if (bengali) cropBn else crop

    fun localizedBestSeason(bengali: Boolean): String =
        if (bengali) bestSeasonBn.ifBlank { bestSeason } else bestSeason

    fun seasonFor(key: String): SeasonGuide? =
        seasons[key] ?: seasons[key.lowercase()]
}

/**
 * Step-by-step pre-planting setup for the Home screen planting flow.
 * Deliberately separate from the post-scan [BriefTreatment] and [SeasonGuide]
 * content so leaf-scan results are never mixed with pre-planting advice.
 */
data class PlantingSetup(
    val land: String,
    val landBn: String,
    val seed: String,
    val seedBn: String,
    val water: String,
    val waterBn: String = "",
    val fertilizer: String = "",
    val fertilizerBn: String = "",
    val precautions: String = "",
    val precautionsBn: String = ""
) {
    fun localizedLand(bengali: Boolean): String = if (bengali) landBn.ifBlank { land } else land

    fun localizedSeed(bengali: Boolean): String = if (bengali) seedBn.ifBlank { seed } else seed

    fun localizedWater(bengali: Boolean): String = if (bengali) waterBn.ifBlank { water } else water

    fun localizedFertilizer(bengali: Boolean): String =
        if (bengali) fertilizerBn.ifBlank { fertilizer } else fertilizer

    fun localizedPrecautions(bengali: Boolean): String =
        if (bengali) precautionsBn.ifBlank { precautions } else precautions

    fun isEmpty(): Boolean = listOf(land, seed, water, fertilizer, precautions).all { it.isBlank() }
}

class CropGuideRepository(private val context: Context) {

    private val treatments: Map<String, BriefTreatment> by lazy { loadTreatments() }
    private val planting: Map<String, PlantingGuide> by lazy { loadPlanting() }

    fun treatment(id: String): BriefTreatment? = treatments[id]

    fun plantingFor(crop: String): PlantingGuide? =
        planting[crop.lowercase()] ?: planting.values.firstOrNull {
            it.crop.equals(crop, ignoreCase = true)
        }

    fun allPlanting(): List<PlantingGuide> = planting.values.toList()

    private fun loadTreatments(): Map<String, BriefTreatment> {
        return runCatching {
            val json = context.assets.open("brief_treatments.json").bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            buildMap {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val id = item.getString("id")
                    put(
                        id,
                        BriefTreatment(
                            id = id,
                            symptoms = item.optString("symptoms"),
                            symptomsBn = item.optString("symptomsBn"),
                            cause = item.optString("cause"),
                            causeBn = item.optString("causeBn"),
                            cultural = item.optString("cultural"),
                            culturalBn = item.optString("culturalBn"),
                            chemical = item.optString("chemical"),
                            chemicalBn = item.optString("chemicalBn"),
                            prevention = item.optString("prevention"),
                            preventionBn = item.optString("preventionBn")
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun loadPlanting(): Map<String, PlantingGuide> {
        return runCatching {
            val json = context.assets.open("planting_guide.json").bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            buildMap {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val crop = item.getString("crop")
                    val seasonsJson = item.getJSONObject("seasons")
                    val seasons = buildMap {
                        val keys = seasonsJson.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val season = seasonsJson.getJSONObject(key)
                            put(
                                key,
                                SeasonGuide(
                                    status = season.optString("status", "moderate"),
                                    window = season.optString("window"),
                                    windowBn = season.optString("windowBn"),
                                    care = season.optString("care"),
                                    careBn = season.optString("careBn"),
                                    risk = season.optString("risk"),
                                    riskBn = season.optString("riskBn")
                                )
                            )
                        }
                    }
                    val setupJson = item.optJSONObject("setup")
                    val setup = setupJson?.let { s ->
                        PlantingSetup(
                            land = s.optString("land"),
                            landBn = s.optString("landBn"),
                            seed = s.optString("seed"),
                            seedBn = s.optString("seedBn"),
                            water = s.optString("water"),
                            waterBn = s.optString("waterBn"),
                            fertilizer = s.optString("fertilizer"),
                            fertilizerBn = s.optString("fertilizerBn"),
                            precautions = s.optString("precautions"),
                            precautionsBn = s.optString("precautionsBn")
                        ).takeIf { !it.isEmpty() }
                    }
                    put(
                        crop.lowercase(),
                        PlantingGuide(
                            crop = crop,
                            cropBn = item.optString("cropBn", crop),
                            bestSeason = item.optString("best_season")
                                .ifBlank { item.optString("bestSeason") },
                            bestSeasonBn = item.optString("best_season_bn")
                                .ifBlank { item.optString("bestSeasonBn") },
                            seasons = seasons,
                            setup = setup
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())
    }
}

/** Concatenates the four sections into a natural sentence list for TTS. */
fun buildNarration(
    bengali: Boolean,
    symptoms: String,
    cause: String,
    cultural: String,
    chemical: String,
    prevention: String
): String {
    val parts = if (bengali) {
        listOf(
            "লক্ষণ" to symptoms,
            "কারণ" to cause,
            "এখনই করণীয়" to cultural,
            "সুপারিশকৃত চিকিৎসা" to chemical,
            "প্রতিরোধ" to prevention
        )
    } else {
        listOf(
            "Symptoms" to symptoms,
            "Cause" to cause,
            "Immediate action" to cultural,
            "Recommended treatment" to chemical,
            "Prevention" to prevention
        )
    }
    return parts
        .filter { it.second.isNotBlank() }
        .joinToString(" ") { (title, body) -> "$title: $body" }
}

/** Narration for the Home screen's five-step pre-planting setup. */
fun buildPlantingNarration(
    bengali: Boolean,
    crop: String,
    land: String,
    seed: String,
    window: String,
    water: String,
    fertilizer: String,
    precautions: String
): String {
    val parts = if (bengali) {
        listOf(
            "ফসল" to crop,
            "জমি প্রস্তুতি, মাটি ও দূরত্ব" to land,
            "বীজ, চারা বা কোঁড় নির্বাচন" to seed,
            "চলতি মৌসুমের রোপণের সময়" to window,
            "সেচ" to water,
            "সার" to fertilizer,
            "মৌসুম ও আবহাওয়ার সতর্কতা" to precautions
        )
    } else {
        listOf(
            "Crop" to crop,
            "Land preparation, soil and spacing" to land,
            "Seed, sapling or sucker selection" to seed,
            "Current-season planting window" to window,
            "Watering" to water,
            "Fertilizer" to fertilizer,
            "Season and weather precautions" to precautions
        )
    }
    return parts
        .filter { it.second.isNotBlank() }
        .joinToString(" ") { (title, body) -> "$title: $body" }
}
