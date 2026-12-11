package com.natormail.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natormail.app.core.model.ThemeMode
import com.natormail.app.data.prefs.UserPrefsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MainThemeUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
)

@HiltViewModel
class MainViewModel @Inject constructor(
    prefsRepo: UserPrefsRepository,
) : ViewModel() {

    val themeState: StateFlow<MainThemeUiState> = prefsRepo.preferences
        .map { prefs ->
            MainThemeUiState(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = MainThemeUiState(),
        )
}
