package com.masahati.app.ui.components

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory

/** Convenience: `val vm: MyViewModel = appViewModel { MyViewModel(container) }`. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(crossinline factory: () -> VM): VM =
    viewModel(factory = viewModelFactory { initializer { factory() } })
