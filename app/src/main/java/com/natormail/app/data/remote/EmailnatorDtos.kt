package com.natormail.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GenerateEmailRequestDto(
    val ids: List<Int>,
)

@Serializable
data class GenerateBulkRequestDto(
    val ids: List<Int>,
    val count: Int,
)

@Serializable
data class MessageListRequestDto(
    val email: String,
    val limit: Int,
)

@Serializable
data class ExtendEmailRequestDto(
    val email: String,
)

@Serializable
data class AddressDto(
    val email: String? = null,
    val type: String? = null,
    @SerialName("email_type_id")
    val emailTypeId: Int? = null,
)

@Serializable
data class BulkAddressesResponseDto(
    val results: List<AddressDto> = emptyList(),
)

@Serializable
data class MessageSummaryDto(
    val id: String? = null,
    @SerialName("messageID")
    val messageIdAlt: String? = null,
    val from: String? = null,
    val subject: String? = null,
    val timestamp: Long? = null,
    @SerialName("time_ago")
    val timeAgo: String? = null,
    val time: String? = null,
    val locked: Boolean? = null,
)

@Serializable
data class MessageListResponseDto(
    val messages: List<MessageSummaryDto> = emptyList(),
)

@Serializable
data class MessageDetailDto(
    val id: String? = null,
    val from: String? = null,
    val subject: String? = null,
    val date: Long? = null,
    val content: String? = null,
    @SerialName("has_attachments")
    val hasAttachments: Boolean? = null,
)

@Serializable
data class StatusResponseDto(
    val status: String? = null,
    val success: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
)
