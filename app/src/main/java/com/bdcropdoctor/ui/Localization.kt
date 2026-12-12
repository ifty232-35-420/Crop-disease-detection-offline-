package com.bdcropdoctor.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * In-app language support. The app ships both `values` (English) and
 * `values-bn` (Bangla) resources; this provider resolves strings from the
 * chosen locale without recreating the Activity, so the toggle updates the
 * whole UI immediately.
 */
class AppStrings(
    private val english: Resources,
    private val bangla: Resources,
    val bengali: Boolean
) {
    fun get(@StringRes id: Int, vararg args: Any): String {
        val resources = if (bengali) bangla else english
        return if (args.isEmpty()) resources.getString(id) else resources.getString(id, *args)
    }
}

val LocalStrings = staticCompositionLocalOf<AppStrings> {
    error("LocalStrings not provided")
}

@Composable
fun rememberAppStrings(bengali: Boolean): AppStrings {
    val context = LocalContext.current
    return androidx.compose.runtime.remember(context, bengali) {
        AppStrings(
            english = resourcesFor(context, Locale.ENGLISH),
            bangla = resourcesFor(context, Locale("bn", "BD")),
            bengali = bengali
        )
    }
}

private fun resourcesFor(context: Context, locale: Locale): Resources {
    val config = Configuration(context.resources.configuration).apply { setLocale(locale) }
    return context.createConfigurationContext(config).resources
}

@Composable
@ReadOnlyComposable
fun localizedString(@StringRes id: Int, vararg args: Any): String =
    LocalStrings.current.get(id, *args)
