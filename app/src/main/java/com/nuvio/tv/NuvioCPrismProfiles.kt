// [fork] Nuvio C round 101 SIDEBAR_PRISM: switching profiles from the Prism sidebar's picker, its PIN prompt and the
// Add Profile form, ported from the proposed official rework (issue #5304). MainActivity keeps one state holder and
// supplies `finish`, which takes the same path as a pick on the profile screen (new profile, Home rebuilt from scratch,
// so nothing of the old profile carries over). A failed lock check never unlocks a profile.
package com.nuvio.tv

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.nuvio.tv.core.auth.AuthManager
import com.nuvio.tv.core.sync.ProfileSyncService
import com.nuvio.tv.data.local.ProfileLockStateDataStore
import com.nuvio.tv.domain.model.AuthState
import com.nuvio.tv.domain.model.UserProfile
import com.nuvio.tv.ui.screens.profile.CreateProfileOverlay
import com.nuvio.tv.ui.screens.profile.CreateProfileResult
import com.nuvio.tv.ui.screens.profile.ProfileSelectionViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal const val PRISM_PROFILE_REQUEST_TIMEOUT_MS = 10_000L

internal class NuvioCPrismSwitch {
    var busy by mutableStateOf(false)
    var switchId by mutableStateOf<Int?>(null)
    var job by mutableStateOf<Job?>(null)
    var pinTarget by mutableStateOf<UserProfile?>(null)
    var pinError by mutableStateOf<String?>(null)
    var addProfileOpen by mutableStateOf(false)

    /** A full-screen form (PIN or Add Profile) owns focus and Back. */
    val overlayOpen: Boolean get() = pinTarget != null || addProfileOpen

    fun cancelCheck() {
        if (!busy && switchId != null) job?.cancel()
    }

    fun choose(
        id: Int,
        activeId: Int,
        scope: CoroutineScope,
        context: Context,
        profiles: () -> List<UserProfile>,
        authManager: AuthManager,
        profileSyncService: ProfileSyncService,
        locks: ProfileLockStateDataStore,
        onLockStates: (Map<Int, Boolean>) -> Unit,
        finish: suspend (Int) -> Unit
    ) {
        if (busy || switchId != null || pinTarget != null || id == activeId) return
        switchId = id
        job = scope.launch(start = CoroutineStart.LAZY) {
            try {
                val requested = profiles().firstOrNull { it.id == id } ?: error("Profile no longer exists")
                val account = authManager.authState.value
                val lockStates = checkNotNull(withTimeoutOrNull(PRISM_PROFILE_REQUEST_TIMEOUT_MS) {
                    // Refresh before selection; a failed check must never unlock a profile.
                    if (account is AuthState.FullAccount) profileSyncService.pullProfileLockStates().getOrThrow()
                    else locks.pinEnabled.first()
                }) { "Timed out checking profile locks" }
                check(authManager.authState.value == account)
                if (account is AuthState.FullAccount) {
                    locks.replaceAll(lockStates)
                    onLockStates(lockStates)
                }
                ensureActive()
                check(authManager.authState.value == account)
                if (lockStates[id] == true) {
                    pinError = null
                    pinTarget = requested
                } else {
                    busy = true
                    finish(id)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                Log.w("NuvioCPrism", "Profile switch failed", error)
                com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, R.string.account_error_generic_retry, Toast.LENGTH_SHORT).show()
            } finally {
                switchId = null
                job = null
                busy = false
            }
        }
        job?.start()
    }

    fun submitPin(
        pin: String,
        scope: CoroutineScope,
        context: Context,
        authManager: AuthManager,
        profileSyncService: ProfileSyncService,
        finish: suspend (Int) -> Unit
    ) {
        val target = pinTarget ?: return
        if (busy) return
        busy = true
        scope.launch {
            try {
                val account = authManager.authState.value
                val result = checkNotNull(withTimeoutOrNull(PRISM_PROFILE_REQUEST_TIMEOUT_MS) {
                    profileSyncService.verifyProfilePin(target.id, pin).getOrThrow()
                }) { "Timed out verifying the profile PIN" }
                check(authManager.authState.value == account)
                if (result.unlocked) {
                    finish(target.id)
                    pinTarget = null
                    pinError = null
                } else {
                    pinError = if (result.retryAfterSeconds > 0) context.getString(R.string.profile_pin_locked, result.retryAfterSeconds)
                    else context.getString(R.string.profile_pin_invalid)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                pinError = context.getString(R.string.profile_pin_verify_error)
            } finally {
                busy = false
            }
        }
    }

    fun dismissPin() {
        if (!busy) {
            pinTarget = null
            pinError = null
        }
    }
}

/** The profile screen's own create form, opened from the Prism picker's Add Profile tile. */
@Composable
internal fun NuvioCPrismAddProfile(
    onClose: () -> Unit,
    viewModel: ProfileSelectionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val profiles by viewModel.profiles.collectAsState()
    val avatarCatalog by viewModel.avatarCatalog.collectAsState()
    val isCreating by viewModel.isCreating.collectAsState()
    CreateProfileOverlay(
        profiles = profiles,
        avatarCatalog = avatarCatalog,
        isCreating = isCreating,
        onDismiss = { if (!isCreating) onClose() },
        onCreateProfile = { name, colorHex, avatarId, copyFromProfileId, copyProviderCredentials ->
            viewModel.createProfile(
                name = name,
                avatarColorHex = colorHex,
                avatarId = avatarId,
                copyFromProfileId = copyFromProfileId,
                copyProviderCredentials = copyProviderCredentials
            ) { result ->
                when (result) {
                    is CreateProfileResult.Created -> {
                        onClose()
                        val sourceName = profiles.firstOrNull { it.id == copyFromProfileId }?.name
                        val message = when {
                            result.settingsCopyResult?.isSuccess == true && sourceName != null ->
                                context.getString(R.string.profile_copy_settings_created_success, sourceName)
                            result.settingsCopyResult?.isFailure == true ->
                                context.getString(R.string.profile_copy_settings_created_error)
                            else -> null
                        }
                        message?.let { com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, it, Toast.LENGTH_SHORT).show() }
                    }
                    CreateProfileResult.Failed ->
                        com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, R.string.profile_create_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    )
}

/**
 * [fork] round 105 PRISM_SWITCH_SMOOTH_105: the picture and title logo of the background shown while the sidebar
 * switches to [profileId], decoded before the fade starts so it never runs over a half-loaded picture (at most 600 ms;
 * a slow logo then simply joins later). Null = no saved picture.
 */
internal suspend fun nuvioCPrepareSwitchCover(context: Context, profileId: Int): String? {
    val app = context.applicationContext
    val url = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { com.nuvio.tv.ui.components.NuvioCTrendingBg.switchUrlFor(app, profileId) }.getOrNull()
    } ?: return null
    withTimeoutOrNull(600L) {
        kotlinx.coroutines.coroutineScope {
            val loader = coil3.SingletonImageLoader.get(app)
            val metrics = app.resources.displayMetrics
            launch {
                loader.execute(
                    coil3.request.ImageRequest.Builder(app).data(java.io.File(java.net.URI(url)))
                        .size(metrics.widthPixels, metrics.heightPixels)
                        .memoryCacheKey("trending-splash-$url").build()
                )
            }
            com.nuvio.tv.ui.components.NuvioCTrendingBg.entryForUrl(url)?.logo?.let { logo ->
                launch { loader.execute(coil3.request.ImageRequest.Builder(app).data(logo).size(500, 200).build()) }
            }
        }
    }
    return url
}
