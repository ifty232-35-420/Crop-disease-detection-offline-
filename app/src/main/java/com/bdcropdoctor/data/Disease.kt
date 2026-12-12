package com.bdcropdoctor.data

data class Disease(
    val id: String,
    val modelLabel: String,
    val crop: String,
    val cropBn: String,
    val name: String,
    val nameBn: String,
    val symptoms: String,
    val symptomsBn: String,
    val cause: String,
    val causeBn: String,
    val cultural: String,
    val culturalBn: String,
    val chemical: String,
    val chemicalBn: String,
    val treatment: String,
    val treatmentBn: String,
    val prevention: String,
    val preventionBn: String,
    val healthy: Boolean = false
) {
    fun localizedName(bengali: Boolean): String = if (bengali) nameBn else name

    fun localizedCrop(bengali: Boolean): String = if (bengali) cropBn else crop

    fun localizedSymptoms(bengali: Boolean): String = if (bengali) symptomsBn else symptoms

    fun localizedCause(bengali: Boolean): String = if (bengali) causeBn else cause

    fun localizedCultural(bengali: Boolean): String = if (bengali) culturalBn else cultural

    fun localizedChemical(bengali: Boolean): String = if (bengali) chemicalBn else chemical

    fun localizedTreatment(bengali: Boolean): String = if (bengali) treatmentBn else treatment

    fun localizedPrevention(bengali: Boolean): String = if (bengali) preventionBn else prevention
}
