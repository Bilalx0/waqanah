package com.waqanah.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.waqanah.app.service.enforcement.BuiltInLists
import com.waqanah.app.service.enforcement.EnforcementMode
import com.waqanah.app.service.hardening.DnsProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "waqanah_preferences")

class WaqanahPreferences(private val context: Context) {

    val selectedTranslationFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_TRANSLATION] ?: "en.sahih"
    }

    val selectedReciterFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_RECITER] ?: "ar.alafasy"
    }

    val enforcementEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ENFORCEMENT_ENABLED] ?: false
    }

    // Alias for backwards compatibility
    val isHardLockEnabledFlow: Flow<Boolean> = enforcementEnabledFlow

    val enforcementModeFlow: Flow<EnforcementMode> = context.dataStore.data.map { prefs ->
        val modeStr = prefs[KEY_ENFORCEMENT_MODE] ?: EnforcementMode.HIDE_AND_SUSPEND.name
        try {
            EnforcementMode.valueOf(modeStr)
        } catch (_: Exception) {
            EnforcementMode.HIDE_AND_SUSPEND
        }
    }

    val allowedBrowserPackageFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALLOWED_BROWSER_PACKAGE]
    }

    val allowListPackagesFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALLOW_LIST_PACKAGES] ?: emptySet()
    }

    val customBlocklistFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_BLOCKLIST] ?: emptySet()
    }

    val hideSystemBrowsersFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HIDE_SYSTEM_BROWSERS] ?: false
    }

    val hiddenByWaqanahFlow: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        val set = prefs[KEY_HIDDEN_BY_WAQANAH] ?: emptySet()
        set.mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size >= 2) {
                parts[0] to parts[1]
            } else null
        }.toMap()
    }

    val uninstalledByWaqanahFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_UNINSTALLED_BY_WAQANAH] ?: emptySet()
    }

    val lastEnforcementAtFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_ENFORCEMENT_AT] ?: 0L
    }

    val dnsProviderFlow: Flow<DnsProvider> = context.dataStore.data.map { prefs ->
        val name = prefs[KEY_DNS_PROVIDER] ?: DnsProvider.FAMILY.name
        try {
            DnsProvider.valueOf(name)
        } catch (_: Exception) {
            DnsProvider.FAMILY
        }
    }

    val customDnsHostFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_CUSTOM_DNS_HOST] ?: ""
    }

    val lockUntilFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_UNTIL] ?: 0L
    }

    val lockStartedAtFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_STARTED_AT] ?: 0L
    }

    val lockPinHashFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_PIN_HASH]
    }

    val lockPinSaltFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_PIN_SALT]
    }

    val lockFailedAttemptsFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_FAILED_ATTEMPTS] ?: 0
    }

    val lockLockoutUntilFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_LOCKOUT_UNTIL] ?: 0L
    }

    val lockLastSeenWallFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_LAST_SEEN_WALL] ?: 0L
    }

    val lockBlockedOffAttemptsFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOCK_BLOCKED_OFF_ATTEMPTS] ?: 0
    }

    val ayahBagSeedFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_BAG_SEED] ?: 0L
    }

    val ayahBagCursorFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_BAG_CURSOR] ?: 0
    }

    val ayahBagPoolSizeFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_BAG_POOL_SIZE] ?: 0
    }

    val ayahCurrentIndexFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_CURRENT_INDEX] ?: -1
    }

    val ayahCurrentDayFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_CURRENT_DAY] ?: -1L
    }

    val ayahCurrentSourceFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_AYAH_CURRENT_SOURCE] ?: "DAILY"
    }

    val blockedPackagesFlow: Flow<Set<String>> = hiddenByWaqanahFlow.map { it.keys }

    suspend fun updateTranslation(translationId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_TRANSLATION] = translationId
        }
    }

    suspend fun updateReciter(reciterId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_RECITER] = reciterId
        }
    }

    suspend fun setEnforcementEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENFORCEMENT_ENABLED] = enabled
        }
    }

    suspend fun setHardLockState(enabled: Boolean) = setEnforcementEnabled(enabled)

    suspend fun setEnforcementMode(mode: EnforcementMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENFORCEMENT_MODE] = mode.name
        }
    }

    suspend fun setAllowedBrowserPackage(packageName: String?) {
        context.dataStore.edit { prefs ->
            if (packageName == null) {
                prefs.remove(KEY_ALLOWED_BROWSER_PACKAGE)
            } else {
                prefs[KEY_ALLOWED_BROWSER_PACKAGE] = packageName
            }
        }
    }

    suspend fun updateAllowList(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALLOW_LIST_PACKAGES] = packages
        }
    }

    suspend fun updateCustomBlocklist(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_BLOCKLIST] = packages
        }
    }

    suspend fun setHideSystemBrowsers(hide: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HIDE_SYSTEM_BROWSERS] = hide
        }
    }

    suspend fun setHiddenByWaqanah(hiddenMap: Map<String, String>) {
        context.dataStore.edit { prefs ->
            val set = hiddenMap.map { "${it.key}|${it.value}" }.toSet()
            prefs[KEY_HIDDEN_BY_WAQANAH] = set
        }
    }

    suspend fun addHiddenPackages(newEntries: Map<String, String>) {
        context.dataStore.edit { prefs ->
            val currentSet = prefs[KEY_HIDDEN_BY_WAQANAH] ?: emptySet()
            val updatedSet = currentSet.toMutableSet()
            newEntries.forEach { (pkg, reason) ->
                updatedSet.add("$pkg|$reason")
            }
            prefs[KEY_HIDDEN_BY_WAQANAH] = updatedSet
        }
    }

    suspend fun removeHiddenPackages(packagesToRemove: Set<String>) {
        context.dataStore.edit { prefs ->
            val currentSet = prefs[KEY_HIDDEN_BY_WAQANAH] ?: emptySet()
            val updatedSet = currentSet.filterNot { entry ->
                val pkg = entry.substringBefore("|")
                packagesToRemove.contains(pkg)
            }.toSet()
            prefs[KEY_HIDDEN_BY_WAQANAH] = updatedSet
        }
    }

    suspend fun addUninstalledPackages(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            val currentSet = prefs[KEY_UNINSTALLED_BY_WAQANAH] ?: emptySet()
            prefs[KEY_UNINSTALLED_BY_WAQANAH] = currentSet + packages
        }
    }

    suspend fun setLastEnforcementAt(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_ENFORCEMENT_AT] = timestamp
        }
    }

    suspend fun setDnsProvider(provider: DnsProvider) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DNS_PROVIDER] = provider.name
        }
    }

    suspend fun setCustomDnsHost(host: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CUSTOM_DNS_HOST] = host
        }
    }

    suspend fun startLock(until: Long, startedAt: Long, pinHash: String?, pinSalt: String?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOCK_UNTIL] = until
            prefs[KEY_LOCK_STARTED_AT] = startedAt
            if (pinHash != null) prefs[KEY_LOCK_PIN_HASH] = pinHash else prefs.remove(KEY_LOCK_PIN_HASH)
            if (pinSalt != null) prefs[KEY_LOCK_PIN_SALT] = pinSalt else prefs.remove(KEY_LOCK_PIN_SALT)
            prefs[KEY_LOCK_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCK_LOCKOUT_UNTIL] = 0L
            prefs[KEY_LOCK_BLOCKED_OFF_ATTEMPTS] = 0
        }
    }

    suspend fun clearLock() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_LOCK_UNTIL)
            prefs.remove(KEY_LOCK_STARTED_AT)
            prefs.remove(KEY_LOCK_PIN_HASH)
            prefs.remove(KEY_LOCK_PIN_SALT)
            prefs.remove(KEY_LOCK_FAILED_ATTEMPTS)
            prefs.remove(KEY_LOCK_LOCKOUT_UNTIL)
            prefs.remove(KEY_LOCK_BLOCKED_OFF_ATTEMPTS)
        }
    }

    suspend fun recordFailedPin(count: Int, lockoutUntil: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOCK_FAILED_ATTEMPTS] = count
            prefs[KEY_LOCK_LOCKOUT_UNTIL] = lockoutUntil
        }
    }

    suspend fun bumpBlockedOff() {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_LOCK_BLOCKED_OFF_ATTEMPTS] ?: 0
            prefs[KEY_LOCK_BLOCKED_OFF_ATTEMPTS] = current + 1
        }
    }

    suspend fun advanceLastSeen(wall: Long) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_LOCK_LAST_SEEN_WALL] ?: 0L
            prefs[KEY_LOCK_LAST_SEEN_WALL] = maxOf(wall, current)
        }
    }

    suspend fun saveAyahDraw(bag: com.waqanah.app.service.ayah.BagState, index: Int, day: Long, source: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AYAH_BAG_SEED] = bag.seed
            prefs[KEY_AYAH_BAG_CURSOR] = bag.cursor
            prefs[KEY_AYAH_BAG_POOL_SIZE] = bag.poolSize
            prefs[KEY_AYAH_CURRENT_INDEX] = index
            prefs[KEY_AYAH_CURRENT_DAY] = day
            prefs[KEY_AYAH_CURRENT_SOURCE] = source
        }
    }

    suspend fun saveAyahDaily(index: Int, day: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AYAH_CURRENT_INDEX] = index
            prefs[KEY_AYAH_CURRENT_DAY] = day
            prefs[KEY_AYAH_CURRENT_SOURCE] = "DAILY"
        }
    }

    companion object {
        private val KEY_SELECTED_TRANSLATION = stringPreferencesKey("selected_translation")
        private val KEY_SELECTED_RECITER = stringPreferencesKey("selected_reciter")
        private val KEY_ENFORCEMENT_ENABLED = booleanPreferencesKey("enforcement_enabled")
        private val KEY_ENFORCEMENT_MODE = stringPreferencesKey("enforcement_mode")
        private val KEY_ALLOWED_BROWSER_PACKAGE = stringPreferencesKey("allowed_browser_package")
        private val KEY_ALLOW_LIST_PACKAGES = stringSetPreferencesKey("allow_list_packages")
        private val KEY_CUSTOM_BLOCKLIST = stringSetPreferencesKey("custom_blocklist")
        private val KEY_HIDE_SYSTEM_BROWSERS = booleanPreferencesKey("hide_system_browsers")
        private val KEY_HIDDEN_BY_WAQANAH = stringSetPreferencesKey("hidden_by_waqanah")
        private val KEY_UNINSTALLED_BY_WAQANAH = stringSetPreferencesKey("uninstalled_by_waqanah")
        private val KEY_LAST_ENFORCEMENT_AT = longPreferencesKey("last_enforcement_at")
        private val KEY_DNS_PROVIDER = stringPreferencesKey("dns_provider")
        private val KEY_CUSTOM_DNS_HOST = stringPreferencesKey("custom_dns_host")
        private val KEY_LOCK_UNTIL = longPreferencesKey("lock_until")
        private val KEY_LOCK_STARTED_AT = longPreferencesKey("lock_started_at")
        private val KEY_LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
        private val KEY_LOCK_PIN_SALT = stringPreferencesKey("lock_pin_salt")
        private val KEY_LOCK_FAILED_ATTEMPTS = intPreferencesKey("lock_failed_attempts")
        private val KEY_LOCK_LOCKOUT_UNTIL = longPreferencesKey("lock_lockout_until")
        private val KEY_LOCK_LAST_SEEN_WALL = longPreferencesKey("lock_last_seen_wall")
        private val KEY_LOCK_BLOCKED_OFF_ATTEMPTS = intPreferencesKey("lock_blocked_off_attempts")
        private val KEY_AYAH_BAG_SEED = longPreferencesKey("ayah_bag_seed")
        private val KEY_AYAH_BAG_CURSOR = intPreferencesKey("ayah_bag_cursor")
        private val KEY_AYAH_BAG_POOL_SIZE = intPreferencesKey("ayah_bag_pool_size")
        private val KEY_AYAH_CURRENT_INDEX = intPreferencesKey("ayah_current_index")
        private val KEY_AYAH_CURRENT_DAY = longPreferencesKey("ayah_current_day")
        private val KEY_AYAH_CURRENT_SOURCE = stringPreferencesKey("ayah_current_source")

        val DEFAULT_BLOCKED_PACKAGES = BuiltInLists.blocklist
    }
}
