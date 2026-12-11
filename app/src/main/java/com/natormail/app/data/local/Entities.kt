package com.natormail.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.core.model.MessageDetail

@Entity(tableName = "saved_addresses")
data class SavedAddressEntity(
    @PrimaryKey
    val email: String,
    val type: String,
    @ColumnInfo(name = "email_type_id")
    val emailTypeId: Int?,
    @ColumnInfo(name = "is_ten_minute")
    val isTenMinute: Boolean,
    @ColumnInfo(name = "expires_at_epoch_ms")
    val expiresAtEpochMs: Long?,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "last_checked_at_epoch_ms")
    val lastCheckedAtEpochMs: Long?,
    @ColumnInfo(name = "is_active")
    val isActive: Boolean,
)

@Entity(
    tableName = "cached_messages",
    foreignKeys = [
        ForeignKey(
            entity = SavedAddressEntity::class,
            parentColumns = ["email"],
            childColumns = ["email"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["email"])],
)
data class CachedMessageEntity(
    @PrimaryKey
    val id: String,
    val email: String,
    val sender: String,
    val subject: String,
    @ColumnInfo(name = "timestamp_epoch_sec")
    val timestampEpochSec: Long?,
    @ColumnInfo(name = "time_ago")
    val timeAgo: String,
    @ColumnInfo(name = "is_locked")
    val isLocked: Boolean,
    @ColumnInfo(name = "is_ad")
    val isAd: Boolean,
    @ColumnInfo(name = "html_content")
    val htmlContent: String?,
    @ColumnInfo(name = "plain_text")
    val plainText: String?,
    @ColumnInfo(name = "has_attachments")
    val hasAttachments: Boolean,
    @ColumnInfo(name = "extracted_codes_csv")
    val extractedCodesCsv: String,
    @ColumnInfo(name = "fetched_at_epoch_ms")
    val fetchedAtEpochMs: Long,
)

fun SavedAddressEntity.toDomain(): Address = Address(
    email = email,
    type = type,
    emailType = EmailType.fromId(emailTypeId),
    isTenMinute = isTenMinute,
    expiresAtEpochMs = expiresAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    lastCheckedAtEpochMs = lastCheckedAtEpochMs,
    isActive = isActive,
)

fun Address.toEntity(): SavedAddressEntity = SavedAddressEntity(
    email = email,
    type = type,
    emailTypeId = emailType?.id,
    isTenMinute = isTenMinute,
    expiresAtEpochMs = expiresAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    lastCheckedAtEpochMs = lastCheckedAtEpochMs,
    isActive = isActive,
)

fun CachedMessageEntity.toDomainMessage(): Message = Message(
    id = id,
    email = email,
    from = sender,
    subject = subject,
    timestampEpochSec = timestampEpochSec,
    timeAgo = timeAgo,
    isLocked = isLocked,
    isAd = isAd,
    extractedCodes = extractedCodesCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() },
    isBodyCached = htmlContent != null || plainText != null,
)

fun CachedMessageEntity.toDomainDetail(): MessageDetail? {
    val html = htmlContent ?: return null
    val plain = plainText.orEmpty()
    return MessageDetail(
        id = id,
        email = email,
        from = sender,
        subject = subject,
        dateEpochSec = timestampEpochSec,
        htmlContent = html,
        plainText = plain,
        hasAttachments = hasAttachments,
        codes = extractedCodesCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
        isFromCache = true,
    )
}
