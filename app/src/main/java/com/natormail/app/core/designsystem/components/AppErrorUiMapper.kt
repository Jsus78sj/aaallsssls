package com.natormail.app.core.designsystem.components

import androidx.annotation.StringRes
import com.natormail.app.R
import com.natormail.app.core.model.AppError

data class AppErrorUiCopy(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val showSettingsAction: Boolean = false,
)

fun AppError.toUiCopy(): AppErrorUiCopy = when (this) {
    AppError.Offline -> AppErrorUiCopy(
        titleRes = R.string.error_offline_title,
        descriptionRes = R.string.error_offline_description,
    )
    is AppError.ChallengeOrNonJson -> AppErrorUiCopy(
        titleRes = R.string.error_challenge_title,
        descriptionRes = R.string.error_challenge_description,
        showSettingsAction = true,
    )
    is AppError.RateLimited -> AppErrorUiCopy(
        titleRes = R.string.error_rate_limited_title,
        descriptionRes = R.string.error_rate_limited_description,
        showSettingsAction = true,
    )
    is AppError.MessageNotFound -> AppErrorUiCopy(
        titleRes = R.string.error_not_found_title,
        descriptionRes = R.string.error_not_found_description,
    )
    is AppError.NetworkError -> AppErrorUiCopy(
        titleRes = R.string.error_network_title,
        descriptionRes = R.string.error_network_description,
    )
    is AppError.ApiError -> AppErrorUiCopy(
        titleRes = R.string.error_api_title,
        descriptionRes = R.string.error_api_description,
        showSettingsAction = true,
    )
}
