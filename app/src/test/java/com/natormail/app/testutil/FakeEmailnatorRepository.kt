package com.natormail.app.testutil

import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.CleanInboxResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.UserPreferences
import com.natormail.app.data.repository.EmailnatorRepository
import com.natormail.app.data.repository.InboxPollEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeEmailnatorRepository : EmailnatorRepository {
    val onlineFlow = MutableStateFlow(true)
    val prefsFlow = MutableStateFlow(UserPreferences())
    val addressesFlow = MutableStateFlow<List<Address>>(emptyList())
    val messagesByEmailFlow = MutableStateFlow<Map<String, List<Message>>>(emptyMap())
    val pollEventsFlow = MutableSharedFlow<InboxPollEvent>(extraBufferCapacity = 4)

    var nextGenerateResult: AppResult<Address>? = null
    var nextBulkResult: AppResult<List<Address>> = AppResult.Success(emptyList())
    var nextRefreshResult: AppResult<List<Message>> = AppResult.Success(emptyList())
    var nextDetailResult: AppResult<MessageDetail> = AppResult.Failure(AppError.MessageNotFound("Missing"))
    var nextDeleteResult: AppResult<Boolean> = AppResult.Success(true)
    var nextExtendResult: AppResult<Boolean> = AppResult.Success(true)
    var nextCleanResult: AppResult<CleanInboxResult> = AppResult.Success(CleanInboxResult(0, 0))
    var nextPingResult: AppResult<PingResult> = AppResult.Success(
        PingResult(UserPreferences.DEFAULT_BASE_URL, 120L, "ping@gmail.com", 0),
    )

    override val isOnline: Flow<Boolean> = onlineFlow
    override val preferences: Flow<UserPreferences> = prefsFlow

    override fun observeActiveAddress(): Flow<Address?> =
        addressesFlow.map { list -> list.firstOrNull { it.isActive } }

    override fun observeSavedAddresses(): Flow<List<Address>> = addressesFlow

    override fun observeMessages(email: String): Flow<List<Message>> =
        messagesByEmailFlow.map { it[email].orEmpty() }

    override suspend fun generateAddress(
        types: List<EmailType>,
        maxEmptyTries: Int,
    ): AppResult<Address> {
        val result = nextGenerateResult ?: AppResult.Success(
            Address(
                email = "gen+1@gmail.com",
                emailType = types.firstOrNull() ?: EmailType.PLUS_GMAIL,
                isActive = true,
            ),
        )
        if (result is AppResult.Success) {
            activateAddress(result.data)
        }
        return result
    }

    override suspend fun createTenMinuteAddress(
        localPart: String?,
        extend: Boolean,
    ): AppResult<Address> {
        val addr = Address(
            email = "${localPart ?: "tenmin123"}@tmpnator.live",
            isTenMinute = true,
            expiresAtEpochMs = 600_000L,
            isActive = true,
        )
        activateAddress(addr)
        return AppResult.Success(addr)
    }

    override suspend fun generateBulk(
        count: Int,
        types: List<EmailType>,
    ): AppResult<List<Address>> = nextBulkResult

    override suspend fun selectActiveAddress(email: String) {
        addressesFlow.value = addressesFlow.value.map { it.copy(isActive = it.email == email) }
    }

    override suspend fun deleteSavedAddress(email: String) {
        addressesFlow.value = addressesFlow.value.filterNot { it.email == email }
    }

    override suspend fun refreshMessages(email: String, limit: Int): AppResult<List<Message>> {
        val res = nextRefreshResult
        if (res is AppResult.Success) {
            messagesByEmailFlow.value = messagesByEmailFlow.value + (email to res.data)
        }
        return res
    }

    override suspend fun getMessageDetail(
        messageId: String,
        email: String,
        forceRefresh: Boolean,
    ): AppResult<MessageDetail> = nextDetailResult

    override suspend fun deleteMessage(messageId: String): AppResult<Boolean> = nextDeleteResult

    override suspend fun cleanInbox(
        email: String,
        unlockedOnly: Boolean,
        delayMs: Long,
    ): AppResult<CleanInboxResult> {
        if (nextCleanResult is AppResult.Success) {
            messagesByEmailFlow.value = messagesByEmailFlow.value + (email to emptyList())
        }
        return nextCleanResult
    }

    override suspend fun extendAddress(email: String): AppResult<Boolean> = nextExtendResult

    override suspend fun ping(): AppResult<PingResult> = nextPingResult

    override fun watchInbox(email: String, intervalSec: Int): Flow<InboxPollEvent> = pollEventsFlow

    private fun activateAddress(address: Address) {
        val deactivated = addressesFlow.value
            .filterNot { it.email == address.email }
            .map { it.copy(isActive = false) }
        addressesFlow.value = listOf(address.copy(isActive = true)) + deactivated
    }
}
