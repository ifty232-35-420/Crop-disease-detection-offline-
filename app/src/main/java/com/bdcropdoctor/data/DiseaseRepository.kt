package com.bdcropdoctor.data

import android.content.Context
import org.json.JSONArray

class DiseaseRepository(private val context: Context) {

    private val diseases: List<Disease> by lazy { load() }

    fun all(): List<Disease> = diseases

    fun find(id: String): Disease? = diseases.firstOrNull { it.id == id }

    fun findByLabel(label: String): Disease? {
        val normalized = label.trim()
        return diseases.firstOrNull { it.modelLabel.equals(normalized, ignoreCase = true) }
    }

    fun search(query: String): List<Disease> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return diseases
        val lower = trimmed.lowercase()
        return diseases.filter {
            it.name.lowercase().contains(lower) ||
                it.nameBn.contains(trimmed) ||
                it.crop.lowercase().contains(lower) ||
                it.cropBn.contains(trimmed)
        }
    }

    private fun load(): List<Disease> {
        return runCatching {
            val json = context.assets.open(ASSET).bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        Disease(
                            id = item.getString("id"),
                            modelLabel = item.getString("modelLabel"),
                            crop = item.getString("crop"),
                            cropBn = item.getString("cropBn"),
                            name = item.getString("name"),
                            nameBn = item.getString("nameBn"),
                            symptoms = item.getString("symptoms"),
                            symptomsBn = item.getString("symptomsBn"),
                            cause = item.optString("cause", ""),
                            causeBn = item.optString("causeBn", ""),
                            cultural = item.optString("cultural", ""),
                            culturalBn = item.optString("culturalBn", ""),
                            chemical = item.optString("chemical", ""),
                            chemicalBn = item.optString("chemicalBn", ""),
                            treatment = item.getString("treatment"),
                            treatmentBn = item.getString("treatmentBn"),
                            prevention = item.getString("prevention"),
                            preventionBn = item.getString("preventionBn"),
                            healthy = item.optBoolean("healthy", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val ASSET = "diseases.json"
    }
}
