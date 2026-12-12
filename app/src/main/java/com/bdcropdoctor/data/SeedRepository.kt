package com.bdcropdoctor.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One purchasable seed/planting-material variant, bilingual and price in BDT. */
data class SeedVariant(
    val variantName: String,
    val variantNameBn: String,
    val brand: String,
    val brandBn: String,
    val weightOrUnit: String,
    val weightOrUnitBn: String,
    val priceBdt: Int,
    val originalPriceBdt: Int? = null,
    val note: String = "",
    val noteBn: String = ""
) {
    fun localizedName(bengali: Boolean): String =
        if (bengali) variantNameBn.ifBlank { variantName } else variantName

    fun localizedBrand(bengali: Boolean): String =
        if (bengali) brandBn.ifBlank { brand } else brand

    fun localizedWeight(bengali: Boolean): String =
        if (bengali) weightOrUnitBn.ifBlank { weightOrUnit } else weightOrUnit

    fun localizedNote(bengali: Boolean): String =
        if (bengali) noteBn.ifBlank { note } else note
}

/** One crop in the seed catalog with its bundled offline photo and variants. */
data class SeedCrop(
    val crop: String,
    val cropBn: String,
    val image: String,
    val variants: List<SeedVariant>
) {
    fun localizedName(bengali: Boolean): String = if (bengali) cropBn else crop
}

/** Whole catalog, including the official order hotline in both scripts. */
data class SeedCatalog(
    val orderPhone: String,
    val orderPhoneBn: String,
    val crops: List<SeedCrop>
) {
    fun localizedPhone(bengali: Boolean): String =
        if (bengali) orderPhoneBn.ifBlank { orderPhone } else orderPhone

    fun totalVariants(): Int = crops.sumOf { it.variants.size }

    fun cropFor(name: String): SeedCrop? =
        crops.firstOrNull { it.crop.equals(name, ignoreCase = true) }

    companion object {
        const val DEFAULT_PHONE = "01608868376"
        const val DEFAULT_PHONE_BN = "০১৬০৮৮৬৮৩৭৬"
    }
}

/**
 * Loads the bundled seed catalog. The catalog is a plain asset so prices and
 * stock can be updated by replacing one JSON file, with no internet needed.
 */
class SeedRepository(private val context: Context) {

    private val catalog: SeedCatalog by lazy { load() }

    fun catalog(): SeedCatalog = catalog

    private fun load(): SeedCatalog = runCatching {
        val json = context.assets.open("seed_catalog.json").bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val cropsJson = root.optJSONArray("crops") ?: JSONArray()
        val crops = buildList {
            for (index in 0 until cropsJson.length()) {
                val item = cropsJson.getJSONObject(index)
                val variantsJson = item.optJSONArray("variants") ?: JSONArray()
                val variants = buildList {
                    for (vIndex in 0 until variantsJson.length()) {
                        val v = variantsJson.getJSONObject(vIndex)
                        val mrp = if (v.has("originalPriceBdt")) {
                            v.optInt("originalPriceBdt", 0).takeIf { it > 0 }
                        } else {
                            null
                        }
                        add(
                            SeedVariant(
                                variantName = v.optString("variantName"),
                                variantNameBn = v.optString("variantNameBn"),
                                brand = v.optString("brand"),
                                brandBn = v.optString("brandBn"),
                                weightOrUnit = v.optString("weightOrUnit"),
                                weightOrUnitBn = v.optString("weightOrUnitBn"),
                                priceBdt = v.optInt("priceBdt", 0),
                                originalPriceBdt = mrp,
                                note = v.optString("note"),
                                noteBn = v.optString("noteBn")
                            )
                        )
                    }
                }
                add(
                    SeedCrop(
                        crop = item.getString("crop"),
                        cropBn = item.optString("cropBn", item.getString("crop")),
                        image = item.optString("image"),
                        variants = variants
                    )
                )
            }
        }
        SeedCatalog(
            orderPhone = root.optString("orderPhone", SeedCatalog.DEFAULT_PHONE),
            orderPhoneBn = root.optString("orderPhoneBn", SeedCatalog.DEFAULT_PHONE_BN),
            crops = crops
        )
    }.getOrElse {
        SeedCatalog(SeedCatalog.DEFAULT_PHONE, SeedCatalog.DEFAULT_PHONE_BN, emptyList())
    }
}
