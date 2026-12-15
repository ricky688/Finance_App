package com.example.vibefinance.ai.a2ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.a2ui.compose.runtime.A2uiMessageParser
import androidx.a2ui.compose.ui.A2uiCatalog
import androidx.a2ui.compose.ui.A2uiMessageProcessor
import androidx.a2ui.compose.ui.catalog.A2uiBasicCatalogV1
import androidx.a2ui.model.processor.A2uiMessageProcessor as A2uiEngine
import androidx.a2ui.model.processor.A2uiSurfaceModel
import androidx.a2ui.model.protocol.A2uiClientErrorMessage
import androidx.a2ui.model.protocol.A2uiClientEventMessage
import androidx.a2ui.model.protocol.A2uiException
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.a2ui.catalog.A2uiAudioPlayerRenderer
import androidx.compose.material3.a2ui.catalog.A2uiImageRenderer
import androidx.compose.material3.a2ui.catalog.A2uiVideoRenderer
import androidx.compose.material3.a2ui.catalog.MaterialA2uiBasicCatalogV1Defaults
import androidx.compose.material3.a2ui.catalog.materialA2uiBasicCatalogV1
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Creates the Material 3 Basic Catalog (v1) backed by Coil for image rendering and minimal
 * placeholder slots for audio/video media so previews and isolated initialization stay lightweight.
 */
internal fun createMaterialA2uiBasicCatalog(context: Context): A2uiCatalog =
    materialA2uiBasicCatalogV1(
        image =
            MaterialA2uiBasicCatalogV1Defaults.image(
                A2uiImageRenderer { url, contentDescription, contentScale, modifier, onError ->
                    AsyncImage(
                        model = url,
                        contentDescription = contentDescription,
                        contentScale = contentScale,
                        modifier = modifier,
                        onError = { state -> onError(state.result.throwable) },
                    )
                }
            ),
        video =
            MaterialA2uiBasicCatalogV1Defaults.video(
                A2uiVideoRenderer { url, modifier, _ ->
                    MediaPlaceholder(label = "Video: $url", modifier = modifier)
                }
            ),
        audioPlayer =
            MaterialA2uiBasicCatalogV1Defaults.audioPlayer(
                A2uiAudioPlayerRenderer { url, contentDescription, modifier, _ ->
                    MediaPlaceholder(
                        label = contentDescription ?: "Audio: $url",
                        modifier = modifier,
                    )
                }
            ),
        functions = A2uiBasicCatalogV1.Functions(context),
    )

@Composable
private fun MediaPlaceholder(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth().padding(12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * ViewModel that initializes the A2UI engine ([A2uiMessageProcessor]) with
 * [materialA2uiBasicCatalogV1], exposes active surfaces as a [StateFlow], and routes outbound
 * client actions and errors through placeholder handlers.
 */
class A2uiViewModel(application: Application) : AndroidViewModel(application) {

    private val messageParser = A2uiMessageParser()

    private val engine: A2uiEngine =
        A2uiMessageProcessor(
            catalogs = listOf(createMaterialA2uiBasicCatalog(application.applicationContext))
        )

    /** Currently active A2UI surfaces managed by the initialized engine. */
    val activeSurfaces: StateFlow<List<A2uiSurfaceModel>> = engine.activeSurfaces

    private val _lastDispatchedAction = MutableStateFlow<A2uiClientEventMessage?>(null)
    val lastDispatchedAction: StateFlow<A2uiClientEventMessage?> =
        _lastDispatchedAction.asStateFlow()

    private val _lastReportedError = MutableStateFlow<A2uiClientErrorMessage?>(null)
    val lastReportedError: StateFlow<A2uiClientErrorMessage?> =
        _lastReportedError.asStateFlow()

    init {
        viewModelScope.launch {
            engine.collectMessages()
        }
        viewModelScope.launch {
            engine.outboundEvents.collect { event ->
                when (event) {
                    is A2uiClientEventMessage -> onDispatchAction(event)
                    is A2uiClientErrorMessage -> onReportError(event)
                }
            }
        }
    }

    /** Parses and enqueues a list/stream of raw A2UI v0.9 JSON payloads into the engine. */
    fun ingestJsonStream(messages: List<String>) {
        messages.forEach { rawJson ->
            try {
                val parsed = messageParser.parse(rawJson)
                engine.processMessage(parsed)
            } catch (e: A2uiException) {
                val error =
                    A2uiClientErrorMessage(
                        code = "PARSE_ERROR",
                        surfaceId = "__global__",
                        message = e.message ?: "Failed to parse A2UI message",
                    )
                engine.processError(error)
                onReportError(error)
            }
        }
    }

    /** Placeholder handler for user interactions emitted by rendered A2UI components. */
    private fun onDispatchAction(action: A2uiClientEventMessage) {
        _lastDispatchedAction.value = action
        Log.d(TAG, "onDispatchAction: $action")
    }

    /** Placeholder handler for validation, runtime, or parsing errors emitted by A2UI. */
    private fun onReportError(error: A2uiClientErrorMessage) {
        _lastReportedError.value = error
        Log.w(TAG, "onReportError: $error")
    }

    private companion object {
        private const val TAG = "A2uiViewModel"
    }
}
