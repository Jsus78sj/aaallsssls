package com.natormail.app.data.repository

import com.google.common.truth.Truth.assertThat
import com.natormail.app.core.common.Clock
import com.natormail.app.core.model.Address
import com.natormail.app.core.model.AppError
import com.natormail.app.core.model.AppResult
import com.natormail.app.core.model.EmailType
import com.natormail.app.core.model.Message
import com.natormail.app.core.model.MessageDetail
import com.natormail.app.core.model.ThemeMode
import com.natormail.app.core.model.UserPreferences
import com.natormail.app.data.local.CachedMessageDao
import com.natormail.app.data.local.CachedMessageEntity
import com.natormail.app.data.local.SavedAddressDao
import com.natormail.app.data.local.SavedAddressEntity
import com.natormail.app.data.prefs.UserPrefsRepository
import com.natormail.app.data.remote.EmailnatorApi
import com.natormail.app.data.remote.NetworkMonitor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

class DefaultEmailnatorRepositoryTest {

    @Test
    fun generateAddress_retriesUntilEmptyInboxFound() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fakeApi = FakeEmailnatorApi().apply {
            generatedQueue.add(Address(email = "busy@gmail.com", emailType = EmailType.PLUS_GMAIL))
            generatedQueue.add(Address(email = "clean@gmail.com", emailType = EmailType.PLUS_GMAIL))
            inboxByEmail["busy@gmail.com"] = listOf(
                Message(id = "m1", email = "busy@gmail.com", from = "x", subject = "old"),
            )
            inboxByEmail["clean@gmail.com"] = emptyList()
        }
        val addressDao = FakeSavedAddressDao()
        val messageDao = FakeCachedMessageDao()
        val repo = DefaultEmailnatorRepository(
            api = fakeApi,
            addressDao = addressDao,
            messageDao = messageDao,
            prefsRepo = FakeUserPrefsRepository(UserPreferences(preferEmptyInbox = true)),
            networkMonitor = FakeNetworkMonitor(online = true),
            clock = Clock { 10_000L },
            ioDispatcher = dispatcher,
        )

        val result = repo.generateAddress(listOf(EmailType.PLUS_GMAIL))
        assertThat(result).isInstanceOf(AppResult.Success::class.java)
        val chosen = (result as AppResult.Success).data
        assertThat(chosen.email).isEqualTo("clean@gmail.com")
        assertThat(addressDao.getActive()?.email).isEqualTo("clean@gmail.com")
    }

    @Test
    fun refreshMessages_preservesAlreadyCachedHtmlBody() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val email = "user@gmail.com"
        val addressDao = FakeSavedAddressDao()
        val messageDao = FakeCachedMessageDao()
        val fakeApi = FakeEmailnatorApi().apply {
            inboxByEmail[email] = listOf(
                Message(id = "msg1", email = email, from = "GitHub", subject = "Verify"),
            )
            detailById["msg1"] = MessageDetail(
                id = "msg1",
                email = email,
                from = "GitHub",
                subject = "Verify",
                htmlContent = "<p>Code 445566</p>",
                plainText = "Code 445566",
                codes = listOf("445566"),
            )
        }
        val network = FakeNetworkMonitor(online = true)
        val repo = DefaultEmailnatorRepository(
            api = fakeApi,
            addressDao = addressDao,
            messageDao = messageDao,
            prefsRepo = FakeUserPrefsRepository(),
            networkMonitor = network,
            clock = Clock { 20_000L },
            ioDispatcher = dispatcher,
        )

        repo.refreshMessages(email)
        val opened = repo.getMessageDetail("msg1", email)
        assertThat(opened).isInstanceOf(AppResult.Success::class.java)
        repo.refreshMessages(email)

        network.setOnline(false)
        val offlineRead = repo.getMessageDetail("msg1", email)
        assertThat(offlineRead).isInstanceOf(AppResult.Success::class.java)
        val detail = (offlineRead as AppResult.Success).data
        assertThat(detail.isFromCache).isTrue()
        assertThat(detail.codes).containsExactly("445566")
    }

    @Test
    fun createTenMinuteAddress_setsTtlAndPersistsEvenOffline() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val addressDao = FakeSavedAddressDao()
        val repo = DefaultEmailnatorRepository(
            api = FakeEmailnatorApi(),
            addressDao = addressDao,
            messageDao = FakeCachedMessageDao(),
            prefsRepo = FakeUserPrefsRepository(),
            networkMonitor = FakeNetworkMonitor(online = false),
            clock = Clock { 1_000L },
            ioDispatcher = dispatcher,
        )

        val res = repo.createTenMinuteAddress(localPart = "demo123", extend = true)
        assertThat(res).isInstanceOf(AppResult.Success::class.java)
        val addr = (res as AppResult.Success).data
        assertThat(addr.email).isEqualTo("demo123@tmpnator.live")
        assertThat(addr.isTenMinute).isTrue()
        assertThat(addr.expiresAtEpochMs).isEqualTo(601_000L)
        assertThat(addressDao.getActive()?.email).isEqualTo("demo123@tmpnator.live")
    }

    private class FakeEmailnatorApi : EmailnatorApi {
        val generatedQueue = ArrayDeque<Address>()
        val inboxByEmail = mutableMapOf<String, List<Message>>()
        val detailById = mutableMapOf<String, MessageDetail>()

        override suspend fun generateEmail(
            baseUrl: String,
            types: List<EmailType>,
            sessionCookie: String?,
        ): AppResult<Address> = generatedQueue.removeFirstOrNull()
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.ApiError("No queued address"))

        override suspend fun generateBulk(
            baseUrl: String,
            count: Int,
            types: List<EmailType>,
            sessionCookie: String?,
        ): AppResult<List<Address>> = AppResult.Success(emptyList())

        override suspend fun messageList(
            baseUrl: String,
            email: String,
            limit: Int,
            includeAds: Boolean,
            includeLocked: Boolean,
            sessionCookie: String?,
        ): AppResult<List<Message>> = AppResult.Success(inboxByEmail[email].orEmpty())

        override suspend fun getMessage(
            baseUrl: String,
            messageId: String,
            email: String,
            sessionCookie: String?,
        ): AppResult<MessageDetail> = detailById[messageId]
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.MessageNotFound("Not found"))

        override suspend fun deleteMessage(
            baseUrl: String,
            messageId: String,
            sessionCookie: String?,
        ): AppResult<Boolean> = AppResult.Success(true)

        override suspend fun extendEmail(
            baseUrl: String,
            email: String,
            sessionCookie: String?,
        ): AppResult<Boolean> = AppResult.Success(true)
    }

    private class FakeSavedAddressDao : SavedAddressDao {
        private val items = MutableStateFlow<List<SavedAddressEntity>>(emptyList())

        override fun observeAll(): Flow<List<SavedAddressEntity>> = items
        override fun observeActive(): Flow<SavedAddressEntity?> =
            items.map { list -> list.firstOrNull { it.isActive } }

        override suspend fun getActive(): SavedAddressEntity? =
            items.value.firstOrNull { it.isActive }

        override suspend fun getByEmail(email: String): SavedAddressEntity? =
            items.value.firstOrNull { it.email == email }

        override suspend fun upsert(entity: SavedAddressEntity) {
            items.value = items.value.filterNot { it.email == entity.email } + entity
        }

        override suspend fun insertAllIgnore(entities: List<SavedAddressEntity>) {
            val existing = items.value.map { it.email }.toSet()
            items.value = items.value + entities.filterNot { it.email in existing }
        }

        override suspend fun clearActiveFlags() {
            items.value = items.value.map { it.copy(isActive = false) }
        }

        override suspend fun markActive(email: String) {
            items.value = items.value.map { it.copy(isActive = it.email == email) }
        }

        override suspend fun updateExpiry(email: String, expiresAtEpochMs: Long) {
            items.value = items.value.map {
                if (it.email == email) it.copy(expiresAtEpochMs = expiresAtEpochMs) else it
            }
        }

        override suspend fun updateLastChecked(email: String, checkedAtEpochMs: Long) {
            items.value = items.value.map {
                if (it.email == email) it.copy(lastCheckedAtEpochMs = checkedAtEpochMs) else it
            }
        }

        override suspend fun deleteByEmail(email: String) {
            items.value = items.value.filterNot { it.email == email }
        }

        override suspend fun deleteAll() {
            items.value = emptyList()
        }
    }

    private class FakeCachedMessageDao : CachedMessageDao {
        private val items = MutableStateFlow<List<CachedMessageEntity>>(emptyList())

        override fun observeByEmail(
            email: String,
            includeAds: Boolean,
            unlockedOnly: Boolean,
        ): Flow<List<CachedMessageEntity>> = items.map { list ->
            list.filter {
                it.email == email && (includeAds || !it.isAd) && (!unlockedOnly || !it.isLocked)
            }
        }

        override suspend fun getAllByEmail(email: String): List<CachedMessageEntity> =
            items.value.filter { it.email == email }

        override suspend fun getById(id: String): CachedMessageEntity? =
            items.value.firstOrNull { it.id == id }

        override suspend fun upsert(entity: CachedMessageEntity) {
            items.value = items.value.filterNot { it.id == entity.id } + entity
        }

        override suspend fun upsertAll(entities: List<CachedMessageEntity>) {
            val map = items.value.associateBy { it.id }.toMutableMap()
            entities.forEach { map[it.id] = it }
            items.value = map.values.toList()
        }

        override suspend fun deleteById(id: String) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun deleteByEmail(email: String) {
            items.value = items.value.filterNot { it.email == email }
        }
    }

    private class FakeUserPrefsRepository(
        initial: UserPreferences = UserPreferences(),
    ) : UserPrefsRepository {
        private val state = MutableStateFlow(initial)
        override val preferences: Flow<UserPreferences> = state
        override suspend fun getCurrent(): UserPreferences = state.value
        override suspend fun setBaseUrl(url: String) { state.value = state.value.copy(baseUrl = url) }
        override suspend fun setPollIntervalSec(seconds: Int) { state.value = state.value.copy(pollIntervalSec = seconds) }
        override suspend fun setIncludeAds(include: Boolean) { state.value = state.value.copy(includeAds = include) }
        override suspend fun setUnlockedOnly(unlockedOnly: Boolean) { state.value = state.value.copy(unlockedOnly = unlockedOnly) }
        override suspend fun setPreferEmptyInbox(preferEmpty: Boolean) { state.value = state.value.copy(preferEmptyInbox = preferEmpty) }
        override suspend fun setSessionCookie(cookie: String) { state.value = state.value.copy(sessionCookie = cookie) }
        override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
        override suspend fun setDynamicColor(enabled: Boolean) { state.value = state.value.copy(dynamicColor = enabled) }
    }

    private class FakeNetworkMonitor(online: Boolean) : NetworkMonitor {
        private val flow = MutableStateFlow(online)
        override val isOnline: Flow<Boolean> = flow
        override fun isCurrentlyOnline(): Boolean = flow.value
        fun setOnline(online: Boolean) { flow.value = online }
    }
}
