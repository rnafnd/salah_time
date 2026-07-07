package com.example.ui

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSavedStateRegistryOwner
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import java.util.Locale

@Composable
fun LocaleWrapper(
  language: String, // "device", "en", "ar"
  content: @Composable () -> Unit
) {
  val context = LocalContext.current
  val locale = androidx.compose.runtime.remember(language) {
    when (language) {
      "en" -> Locale("en")
      "ar" -> Locale("ar")
      else -> Locale.getDefault()
    }
  }

  val localizedContext = androidx.compose.runtime.remember(locale) {
    Locale.setDefault(locale)
    val config = android.content.res.Configuration(context.resources.configuration)
    config.setLocale(locale)
    context.createConfigurationContext(config)
  }

  val layoutDirection = if (locale.language == "ar") {
    LayoutDirection.Rtl
  } else {
    LayoutDirection.Ltr
  }

  // Capture original owners before overriding LocalContext
  val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
  val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
  val savedStateRegistryOwner = LocalSavedStateRegistryOwner.current
  val viewModelStoreOwner = LocalViewModelStoreOwner.current

  val providers = androidx.compose.runtime.remember(
    localizedContext,
    layoutDirection,
    activityResultRegistryOwner,
    onBackPressedDispatcherOwner,
    savedStateRegistryOwner,
    viewModelStoreOwner
  ) {
    val list = mutableListOf<androidx.compose.runtime.ProvidedValue<*>>(
      LocalContext provides localizedContext,
      LocalLayoutDirection provides layoutDirection
    )
    if (activityResultRegistryOwner != null) {
      list.add(LocalActivityResultRegistryOwner provides activityResultRegistryOwner)
    }
    if (onBackPressedDispatcherOwner != null) {
      list.add(LocalOnBackPressedDispatcherOwner provides onBackPressedDispatcherOwner)
    }
    if (savedStateRegistryOwner != null) {
      list.add(LocalSavedStateRegistryOwner provides savedStateRegistryOwner)
    }
    if (viewModelStoreOwner != null) {
      list.add(LocalViewModelStoreOwner provides viewModelStoreOwner)
    }
    list.toTypedArray()
  }

  CompositionLocalProvider(
    *providers
  ) {
    content()
  }

}

