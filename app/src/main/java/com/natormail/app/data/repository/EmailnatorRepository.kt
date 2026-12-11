package com.natormail.app.data.repository

import com.natormail.app.core.common.Clock
import com.natormail.app.core.common.IoDispatcher
import com.natormail.app.core.common.LocalPartGenerator
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.CleanInboxResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.core.model.PingResult
import com.natormail.app.core.model.UserPreferences
import com.natormail.app.data.local.CachedMessageDao
import com.natormail.app.data.local.CachedMessageEntity
import com.natormail.app.data.local.SavedAddressDao
import com.natormail.app.data.local.toDomain
import com.natormail.app.data.local.toDomainDetail
import com.natormail.app.data.local.toDomainMessage
import com.natormail.app.data.local.toEntity
import com.natormail.app.data.prefs.UserPrefsRepository
import com.natormail.app.data.remote.EmailnatorApi
import com.natormail.app.data.remote.NetworkMonitor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class InboxPollEvent(
    val newMessages: List<Message>,
    val allMessages: List<Message>,
    val error: AppError? = null,
)

interface EmailnatorRepository {
    val isOnline: Flow<Boolean>
    val preferences: Flow<UserPreferences>

    fun observeActiveAddress(): Flow<Address?>
    fun observeSavedAddresses(): Flow<List<Address>>
    fun observeMessages(email: String): Flow<List<Message>>

    suspend fun generateAddress(
        types: List<EmailType>,
        maxEmptyTries: Int = 8,
    ): AppResult<Address>

    suspend fun createTenMinuteAddress(
        localPart: String? = null,
        extend: Boolean = true,
    ): AppResult<Address>

    suspend fun generateBulk(
        count: Int,
        types: List<EmailType>,
    ): AppResult<List<Address>>

    suspend fun selectActiveAddress(email: String)
    suspend fun deleteSavedAddress(email: String)

    suspend fun refreshMessages(email: String, limit: Int = 20): AppResult<List<Message>>
    suspend fun getMessageDetail(
        messageId: String,
        email: String = "",
        forceRefresh: Boolean = false,
    ): AppResult<MessageDetail>

    suspend fun deleteMessage(messageId: String): AppResult<Boolean>
    suspend fun cleanInbox(
        email: String,
        unlockedOnly: Boolean = false,
        delayMs: Long = 250L,
    ): AppResult<CleanInboxResult>

    suspend fun extendAddress(email: String): AppResult<Boolean>
    suspend fun ping(): AppResult<PingResult>

    fun watchInbox(email: String, intervalSec: Int): Flow<InboxPollEvent>
}

@Singleton
class DefaultEmailnatorRepository @Inject constructor(
    private val api: EmailnatorApi,
    private val addressDao: SavedAddressDao,
    private val messageDao: CachedMessageDao,
    private val prefsRepo: UserPrefsRepository,
    private val networkMonitor: NetworkMonitor,
    private val clock: Clock,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : EmailnatorRepository {

    override val isOnline: Flow<Boolean> = networkMonitor.isOnline
    override val preferences: Flow<UserPreferences> = prefsRepo.preferences

    override fun observeActiveAddress(): Flow<Address?> =
        addressDao.observeActive().map { it?.toDomain() }

    override fun observeSavedAddresses(): Flow<List<Address>> =
        addressDao.observeAll().map { list -> list.map { it.toDomain() } }

    @Suppress("OPT_IN_USAGE")
    override fun observeMessages(email: String): Flow<List<Message>> =
        prefsRepo.preferences.flatMapLatest { prefs ->
            messageDao.observeByEmail(
                email = email,
                includeAds = prefs.includeAds,
                unlockedOnly = prefs.unlockedOnly,
            ).map { entities -> entities.map { it.toDomainMessage() } }
        }

    override suspend fun generateAddress(
        types: List<EmailType>,
        maxEmptyTries: Int,
    ): AppResult<Address> = withContext(ioDispatcher) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        val prefs = prefsRepo.getCurrent()
        val tries = if (prefs.preferEmptyInbox) maxEmptyTries.coerceIn(1, 8) else 1
        var lastAddress: Address? = null

        for (attempt in 1..tries) {
            val generated = api.generateEmail(
                baseUrl = prefs.baseUrl,
                types = types,
                sessionCookie = prefs.sessionCookie.ifBlank { null },
            )
            when (generated) {
                is AppResult.Failure -> {
                    if (lastAddress != null) break
                    return@withContext generated
                }
                is AppResult.Success -> {
                    val candidate = generated.data
                    lastAddress = candidate
                    if (!prefs.preferEmptyInbox || attempt == tries) break

                    val check = api.messageList(
                        baseUrl = prefs.baseUrl,
                        email = candidate.email,
                        limit = 5,
                        includeAds = false,
                        includeLocked = true,
                        sessionCookie = prefs.sessionCookie.ifBlank { null },
                    )
                    val isEmpty = (check as? AppResult.Success)?.data?.isEmpty() ?: true
                    if (isEmpty) break
                }
            }
        }

        val chosen = lastAddress
            ?: return@withContext AppResult.Failure(AppError.ApiError("Could not generate address"))
        val activeAddress = chosen.copy(isActive = true, createdAtEpochMs = clock.nowEpochMs())
        addressDao.upsertAndActivate(activeAddress.toEntity())
        AppResult.Success(activeAddress)
    }

    override suspend fun createTenMinuteAddress(
        localPart: String?,
        extend: Boolean,
    ): AppResult<Address> = withContext(ioDispatcher) {
        val cleanLocal = localPart?.trim()?.takeIf { it.isNotBlank() }
            ?: LocalPartGenerator.randomLocalPart()
        val email = "$cleanLocal@${UserPreferences.TEN_MINUTE_DOMAIN}"
        val now = clock.nowEpochMs()

        if (extend && networkMonitor.isCurrentlyOnline()) {
            val prefs = prefsRepo.getCurrent()
            api.extendEmail(
                baseUrl = prefs.baseUrl,
                email = email,
                sessionCookie = prefs.sessionCookie.ifBlank { null },
            )
        }

        val address = Address(
            email = email,
            type = "PUBLIC",
            emailType = null,
            isTenMinute = true,
            expiresAtEpochMs = now + UserPreferences.TEN_MINUTE_TTL_MS,
            createdAtEpochMs = now,
            isActive = true,
        )
        addressDao.upsertAndActivate(address.toEntity())
        AppResult.Success(address)
    }

    override suspend fun generateBulk(
        count: Int,
        types: List<EmailType>,
    ): AppResult<List<Address>> = withContext(ioDispatcher) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        val prefs = prefsRepo.getCurrent()
        val result = api.generateBulk(
            baseUrl = prefs.baseUrl,
            count = count,
            types = types,
            sessionCookie = prefs.sessionCookie.ifBlank { null },
        )
        if (result is AppResult.Success && result.data.isNotEmpty()) {
            addressDao.insertAllIgnore(result.data.map { it.toEntity() })
        }
        result
    }

    override suspend fun selectActiveAddress(email: String) = withContext(ioDispatcher) {
        addressDao.setActive(email)
    }

    override suspend fun deleteSavedAddress(email: String) = withContext(ioDispatcher) {
        addressDao.deleteByEmail(email)
    }

    override suspend fun refreshMessages(
        email: String,
        limit: Int,
    ): AppResult<List<Message>> = withContext(ioDispatcher) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        val prefs = prefsRepo.getCurrent()
        val remote = api.messageList(
            baseUrl = prefs.baseUrl,
            email = email,
            limit = limit,
            includeAds = true,
            includeLocked = true,
            sessionCookie = prefs.sessionCookie.ifBlank { null },
        )
        when (remote) {
            is AppResult.Failure -> remote
            is AppResult.Success -> {
                val now = clock.nowEpochMs()
                if (addressDao.getByEmail(email) == null) {
                    addressDao.upsert(
                        Address(email = email, createdAtEpochMs = now, isActive = true).toEntity(),
                    )
                }
                addressDao.updateLastChecked(email, now)

                val existingById = messageDao.getAllByEmail(email).associateBy { it.id }
                val mergedEntities = remote.data.map { msg ->
                    val existing = existingById[msg.id]
                    val codes = if (existing != null && existing.extractedCodesCsv.isNotBlank()) {
                        existing.extractedCodesCsv
                    } else {
                        msg.extractedCodes.joinToString(",")
                    }
                    CachedMessageEntity(
                        id = msg.id,
                        email = email,
                        sender = msg.from,
                        subject = msg.subject,
                        timestampEpochSec = msg.timestampEpochSec,
                        timeAgo = msg.timeAgo,
                        isLocked = msg.isLocked,
                        isAd = msg.isAd,
                        htmlContent = existing?.htmlContent,
                        plainText = existing?.plainText,
                        hasAttachments = existing?.hasAttachments ?: false,
                        extractedCodesCsv = codes,
                        fetchedAtEpochMs = existing?.fetchedAtEpochMs ?: now,
                    )
                }
                messageDao.upsertAll(mergedEntities)

                val filtered = mergedEntities
                    .filter { (prefs.includeAds || !it.isAd) && (!prefs.unlockedOnly || !it.isLocked) }
                    .map { it.toDomainMessage() }
                AppResult.Success(filtered)
            }
        }
    }

    override suspend fun getMessageDetail(
        messageId: String,
        email: String,
        forceRefresh: Boolean,
    ): AppResult<MessageDetail> = withContext(ioDispatcher) {
        val cached = messageDao.getById(messageId)
        val cachedDetail = cached?.toDomainDetail()

        if (!forceRefresh && cachedDetail != null) {
            return@withContext AppResult.Success(cachedDetail)
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext if (cachedDetail != null) {
                AppResult.Success(cachedDetail)
            } else {
                AppResult.Failure(AppError.Offline)
            }
        }

        val prefs = prefsRepo.getCurrent()
        val remote = api.getMessage(
            baseUrl = prefs.baseUrl,
            messageId = messageId,
            email = cached?.email ?: email,
            sessionCookie = prefs.sessionCookie.ifBlank { null },
        )

        when (remote) {
            is AppResult.Success -> {
                val detail = remote.data
                val ownerEmail = cached?.email ?: email
                if (ownerEmail.isNotBlank()) {
                    if (addressDao.getByEmail(ownerEmail) == null) {
                        addressDao.upsert(
                            Address(
                                email = ownerEmail,
                                createdAtEpochMs = clock.nowEpochMs(),
                            ).toEntity(),
                        )
                    }
                    messageDao.upsert(
                        CachedMessageEntity(
                            id = detail.id,
                            email = ownerEmail,
                            sender = detail.from,
                            subject = detail.subject,
                            timestampEpochSec = detail.dateEpochSec ?: cached?.timestampEpochSec,
                            timeAgo = cached?.timeAgo.orEmpty(),
                            isLocked = cached?.isLocked ?: false,
                            isAd = cached?.isAd ?: false,
                            htmlContent = detail.htmlContent,
                            plainText = detail.plainText,
                            hasAttachments = detail.hasAttachments,
                            extractedCodesCsv = detail.codes.joinToString(","),
                            fetchedAtEpochMs = clock.nowEpochMs(),
                        ),
                    )
                }
                AppResult.Success(detail)
            }
            is AppResult.Failure -> {
                if (cachedDetail != null) AppResult.Success(cachedDetail) else remote
            }
        }
    }

    override suspend fun deleteMessage(messageId: String): AppResult<Boolean> =
        withContext(ioDispatcher) {
            if (!networkMonitor.isCurrentlyOnline()) {
                return@withContext AppResult.Failure(AppError.Offline)
            }
            val prefs = prefsRepo.getCurrent()
            val result = api.deleteMessage(
                baseUrl = prefs.baseUrl,
                messageId = messageId,
                sessionCookie = prefs.sessionCookie.ifBlank { null },
            )
            if (result is AppResult.Success && result.data) {
                messageDao.deleteById(messageId)
            }
            result
        }

    override suspend fun cleanInbox(
        email: String,
        unlockedOnly: Boolean,
        delayMs: Long,
    ): AppResult<CleanInboxResult> = withContext(ioDispatcher) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        val prefs = prefsRepo.getCurrent()
        val listResult = api.messageList(
            baseUrl = prefs.baseUrl,
            email = email,
            limit = 50,
            includeAds = false,
            includeLocked = !unlockedOnly,
            sessionCookie = prefs.sessionCookie.ifBlank { null },
        )
        when (listResult) {
            is AppResult.Failure -> listResult
            is AppResult.Success -> {
                val targets = listResult.data
                var deleted = 0
                for (msg in targets) {
                    val res = api.deleteMessage(
                        baseUrl = prefs.baseUrl,
                        messageId = msg.id,
                        sessionCookie = prefs.sessionCookie.ifBlank { null },
                    )
                    if (res is AppResult.Success && res.data) {
                        deleted++
                        messageDao.deleteById(msg.id)
                    }
                    if (delayMs > 0L) delay(delayMs)
                }
                AppResult.Success(CleanInboxResult(deletedCount = deleted, targetCount = targets.size))
            }
        }
    }

    override suspend fun extendAddress(email: String): AppResult<Boolean> =
        withContext(ioDispatcher) {
            if (!networkMonitor.isCurrentlyOnline()) {
                return@withContext AppResult.Failure(AppError.Offline)
            }
            val prefs = prefsRepo.getCurrent()
            val result = api.extendEmail(
                baseUrl = prefs.baseUrl,
                email = email,
                sessionCookie = prefs.sessionCookie.ifBlank { null },
            )
            if (result is AppResult.Success && result.data) {
                addressDao.updateExpiry(
                    email = email,
                    expiresAtEpochMs = clock.nowEpochMs() + UserPreferences.TEN_MINUTE_TTL_MS,
                )
            }
            result
        }

    override suspend fun ping(): AppResult<PingResult> = withContext(ioDispatcher) {
        if (!networkMonitor.isCurrentlyOnline()) {
            return@withContext AppResult.Failure(AppError.Offline)
        }
        val prefs = prefsRepo.getCurrent()
        val t0 = clock.nowEpochMs()
        val gen = api.generateEmail(
            baseUrl = prefs.baseUrl,
            types = listOf(EmailType.PLUS_GMAIL),
            sessionCookie = prefs.sessionCookie.ifBlank { null },
        )
        when (gen) {
            is AppResult.Failure -> gen
            is AppResult.Success -> {
                val latency = (clock.nowEpochMs() - t0).coerceAtLeast(0L)
                val msgs = api.messageList(
                    baseUrl = prefs.baseUrl,
                    email = gen.data.email,
                    limit = 5,
                    includeAds = false,
                    includeLocked = true,
                    sessionCookie = prefs.sessionCookie.ifBlank { null },
                )
                val inboxSize = (msgs as? AppResult.Success)?.data?.size ?: 0
                AppResult.Success(
                    PingResult(
                        baseUrl = prefs.baseUrl,
                        latencyMs = latency,
                        sampleAddress = gen.data.email,
                        sampleInboxSize = inboxSize,
                    ),
                )
            }
        }
    }

    override fun watchInbox(email: String, intervalSec: Int): Flow<InboxPollEvent> = flow {
        val safeIntervalMs = intervalSec.coerceIn(3, 120) * 1_000L
        val seenIds = messageDao.getAllByEmail(email).mapTo(HashSet()) { it.id }

        while (currentCoroutineContext().isActive) {
            when (val res = refreshMessages(email = email, limit = 20)) {
                is AppResult.Success -> {
                    val fresh = res.data.filter { it.id !in seenIds }
                    fresh.forEach { seenIds.add(it.id) }
                    emit(InboxPollEvent(newMessages = fresh, allMessages = res.data))
                }
                is AppResult.Failure -> {
                    emit(InboxPollEvent(newMessages = emptyList(), allMessages = emptyList(), error = res.error))
                }
            }
            delay(safeIntervalMs)
        }
    }.flowOn(ioDispatcher)
}
