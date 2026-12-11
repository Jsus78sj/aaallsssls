package com.natormail.app.navigation

import kotlinx.serialization.Serializable

@Serializable
data object InboxDestination

@Serializable
data object AddressesDestination

@Serializable
data object SettingsDestination

@Serializable
data class ReaderDestination(
    val messageId: String,
    val email: String,
)
