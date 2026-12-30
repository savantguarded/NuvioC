package com.nuvio.tv.ui.screens.settings

// [fork] Nuvio C round 37 `api_keys`: TheTVDB and OMDb pages under Settings > Integrations, built like official's
// Anime-Skip page (header, one card, a key row showing "Not set" or the last four characters, and the same key
// dialog with Cancel / Clear / Save). Save checks the key first; a key the service refuses isn't kept.
// Keys are kept with the profile (NuvioCApiKeys). Round 136: + Seekr, whose window also shows a code to paste the key from a phone.

import android.content.Context
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Border
import com.nuvio.tv.ui.components.PopupButton134 as Button // [fork] round 134: keeps its width in pop-ups
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.calendar.tvdbKeyWorks
import com.nuvio.tv.core.nuvioc.NuvioCApiKeys
import com.nuvio.tv.data.remote.api.TvdbApi
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NuvioCKeyService(val title: Int, val page: Int, val hint: Int, val dialog: Int, val dialogHint: Int) { // [fork] round 47: OMDb removed
    TVDB(R.string.nuvio_c_tvdb_title, R.string.nuvio_c_tvdb_page_subtitle, R.string.nuvio_c_tvdb_key_subtitle, R.string.nuvio_c_tvdb_dialog_title, R.string.nuvio_c_tvdb_dialog_subtitle),
    SEEKR(R.string.nuvio_c_seekr_title, R.string.nuvio_c_seekr_page_subtitle, R.string.nuvio_c_seekr_key_subtitle, R.string.nuvio_c_seekr_dialog_title, R.string.nuvio_c_seekr_dialog_subtitle)
}

@HiltViewModel
class NuvioCApiKeysViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tvdbApi: TvdbApi
) : ViewModel() {
    init { NuvioCApiKeys.ensureLoaded(context) }

    val keys = NuvioCApiKeys.keys

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    /** Checks then saves; [onResult] gets null on success, else the message to show. Blank = clear. */
    fun save(service: NuvioCKeyService, key: String, onResult: (Int?) -> Unit) {
        val value = key.trim()
        if (value.isEmpty()) {
            store(service, "")
            onResult(null)
            return
        }
        viewModelScope.launch {
            _saving.value = true
            val works = when (service) {
                NuvioCKeyService.TVDB -> tvdbKeyWorks(tvdbApi, value)
                NuvioCKeyService.SEEKR -> if (com.nuvio.tv.core.server.NuvioCKeyServer136.looksLikeKey(value)) com.nuvio.tv.core.nuvioc.NuvioCSeekr136.keyWorks(value) else false
            }
            _saving.value = false
            when (works) {
                true -> { store(service, value); onResult(null) }
                false -> onResult(R.string.nuvio_c_key_refused)
                null -> onResult(R.string.nuvio_c_key_unreachable)
            }
        }
    }

    private fun store(service: NuvioCKeyService, value: String) = when (service) {
        NuvioCKeyService.TVDB -> NuvioCApiKeys.setTvdb(context, value)
        NuvioCKeyService.SEEKR -> NuvioCApiKeys.setSeekr(context, value)
    }
}

@Composable
internal fun NuvioCApiKeyContent(
    service: NuvioCKeyService,
    initialFocusRequester: FocusRequester? = null,
    viewModel: NuvioCApiKeysViewModel = hiltViewModel()
) {
    val keys by viewModel.keys.collectAsState()
    val current = when (service) {
        NuvioCKeyService.TVDB -> keys?.tvdb
        NuvioCKeyService.SEEKR -> keys?.seekr
    }.orEmpty()
    var showDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingsDetailHeader(
            title = stringResource(service.title),
            subtitle = stringResource(service.page)
        )
        SettingsGroupCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val listState = rememberLazyListState()
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = NuvioTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "nuvio_c_key_${service.name}") {
                        SettingsActionRow(
                            title = stringResource(R.string.nuvio_c_key_row_title),
                            subtitle = stringResource(service.hint),
                            value = NuvioCApiKeys.masked(current, stringResource(R.string.mdblist_not_set)),
                            onClick = { showDialog = true },
                            modifier = Modifier
                                .padding(top = NuvioTheme.spacing.xxs)
                                .then(if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier)
                        )
                    }
                }
                SettingsVerticalScrollIndicators(state = listState)
            }
        }
    }

    if (showDialog) {
        NuvioCApiKeyDialog(
            service = service,
            currentValue = current,
            viewModel = viewModel,
            onDone = { showDialog = false },
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun NuvioCApiKeyDialog(
    service: NuvioCKeyService,
    currentValue: String,
    viewModel: NuvioCApiKeysViewModel,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember(currentValue) { mutableStateOf(currentValue) }
    var isInputFocused by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val saving by viewModel.saving.collectAsState()
    val context = LocalContext.current
    val onResult: (Int?) -> Unit = { error ->
        if (error == null) onDone() else com.nuvio.tv.ui.components.NuvioCMessage112.makeText(context, context.getString(error), Toast.LENGTH_SHORT).show()
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(service.dialog),
        subtitle = stringResource(service.dialogHint),
        width = 700.dp
    ) {
        if (service == NuvioCKeyService.SEEKR) NuvioCPhoneKey136(stringResource(service.title)) { key -> // [fork] round 136
            value = key
            viewModel.save(service, key, onResult)
        }
        Card(
            onClick = { inputFocusRequester.requestFocus() },
            modifier = Modifier.fillMaxWidth().onFocusChanged { isInputFocused = it.isFocused || it.hasFocus },
            colors = CardDefaults.colors(
                containerColor = NuvioTheme.colors.BackgroundElevated,
                focusedContainerColor = NuvioTheme.colors.BackgroundElevated
            ),
            border = CardDefaults.border(
                border = Border(
                    border = androidx.compose.foundation.BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                ),
                focusedBorder = Border(
                    border = NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
                )
            ),
            shape = CardDefaults.shape(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)),
            scale = CardDefaults.scale(focusedScale = 1f)
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = NuvioTheme.spacing.md)) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                        .onKeyEvent { event ->
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER &&
                                event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboardController?.hide() }),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = NuvioTheme.colors.TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(
                        if (isInputFocused) NuvioTheme.colors.Primary
                        else androidx.compose.ui.graphics.Color.Transparent
                    ),
                    decorationBox = { innerTextField ->
                        if (value.isBlank()) {
                            Text(
                                text = stringResource(R.string.nuvio_c_key_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTheme.colors.TextTertiary
                            )
                        }
                        innerTextField()
                    }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundElevated,
                    contentColor = NuvioTheme.colors.TextPrimary
                )
            ) { Text(stringResource(R.string.action_cancel)) }
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.sm))
            Button(
                onClick = { viewModel.save(service, "", onResult) },
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundElevated,
                    contentColor = NuvioTheme.colors.TextPrimary
                )
            ) { Text(stringResource(R.string.action_clear)) }
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.sm))
            Button(
                onClick = { if (!saving) viewModel.save(service, value, onResult) },
                colors = ButtonDefaults.colors(
                    containerColor = NuvioTheme.colors.BackgroundCard,
                    contentColor = NuvioTheme.colors.TextPrimary
                )
            ) {
                Text(if (saving) stringResource(R.string.action_saving) else stringResource(R.string.action_save))
            }
        }
    }
}

/** [fork] round 136: a code to scan; the page behind it runs only while this window is open. The key is checked and saved as it arrives. */
@Composable
private fun NuvioCPhoneKey136(service: String, onKey: (String) -> Unit) {
    val context = LocalContext.current
    val main = androidx.compose.runtime.rememberCoroutineScope()
    val arrived by androidx.compose.runtime.rememberUpdatedState(onKey)
    var address by remember { mutableStateOf<String?>(null) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val server = com.nuvio.tv.core.server.NuvioCKeyServer136.start(service) { key -> main.launch { arrived(key) } }
        val ip = com.nuvio.tv.core.server.DeviceIpAddress.get(context)
        address = if (server != null && ip != null) "$ip:${server.path}" else null
        onDispose { server?.stop() }
    }
    val to = address ?: return // no network: only the box to type in
    val code = remember(to) { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate("http://$to", 380, 2).asImageBitmap() }.getOrNull() } ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.lg), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        androidx.compose.foundation.Image(code, contentDescription = null, modifier = Modifier.size(132.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xs)) {
            Text(stringResource(R.string.nuvio_c_seekr_phone), style = MaterialTheme.typography.bodyMedium, color = NuvioTheme.colors.TextPrimary)
            Text(to, style = MaterialTheme.typography.bodySmall, color = NuvioTheme.colors.TextSecondary)
        }
    }
}
