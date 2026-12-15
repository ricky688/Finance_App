package com.example.vibefinance.ai.a2ui

import androidx.a2ui.compose.runtime.A2uiMessageParser
import androidx.a2ui.compose.ui.A2uiMessageProcessor
import androidx.a2ui.model.processor.A2uiSurfaceModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.a2ui.A2uiSurface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

/** Sample A2UI v0.9 JSON stream showing a Material 3 Card, TextField, and Button. */
internal object A2uiSampleMockStream {
    private const val SURFACE_ID = "a2ui_sample_surface"
    private const val BASIC_CATALOG_ID =
        "https://a2ui.org/specification/v0_9/catalogs/basic/catalog.json"

    val messages: List<String> =
        listOf(
            """
            {
              "version": "v0.9",
              "createSurface": {
                "surfaceId": "$SURFACE_ID",
                "catalogId": "$BASIC_CATALOG_ID",
                "sendDataModel": true
              }
            }
            """.trimIndent(),
            """
            {
              "version": "v0.9",
              "updateDataModel": {
                "surfaceId": "$SURFACE_ID",
                "path": "/",
                "value": {
                  "heading": "A2UI Basic Catalog Preview",
                  "memo": "Coffee HK$38.00"
                }
              }
            }
            """.trimIndent(),
            """
            {
              "version": "v0.9",
              "updateComponents": {
                "surfaceId": "$SURFACE_ID",
                "components": [
                  {
                    "id": "root",
                    "component": "Card",
                    "child": "card_column"
                  },
                  {
                    "id": "card_column",
                    "component": "Column",
                    "children": [
                      "card_title",
                      "memo_field",
                      "submit_button"
                    ]
                  },
                  {
                    "id": "card_title",
                    "component": "Text",
                    "text": { "path": "/heading" },
                    "variant": "h3"
                  },
                  {
                    "id": "memo_field",
                    "component": "TextField",
                    "label": "Memo",
                    "value": { "path": "/memo" },
                    "variant": "shortText"
                  },
                  {
                    "id": "submit_button",
                    "component": "Button",
                    "child": "submit_button_label",
                    "variant": "primary",
                    "action": {
                      "event": {
                        "name": "submit_sample_form",
                        "context": {
                          "memo": { "path": "/memo" }
                        }
                      }
                    }
                  },
                  {
                    "id": "submit_button_label",
                    "component": "Text",
                    "text": "Send Action",
                    "variant": "body"
                  }
                ]
              }
            }
            """.trimIndent(),
        )
}

/**
 * Isolated sample screen backed by [A2uiViewModel] that streams the mock v0.9 JSON messages on
 * first launch. Not wired into the shipping app navigation.
 */
@Composable
fun A2uiSampleScreen(
    modifier: Modifier = Modifier,
    viewModel: A2uiViewModel = viewModel(),
) {
    val activeSurfaces by viewModel.activeSurfaces.collectAsState()

    LaunchedEffect(viewModel) {
        if (activeSurfaces.isEmpty()) {
            viewModel.ingestJsonStream(A2uiSampleMockStream.messages)
        }
    }

    A2uiSampleContent(
        activeSurfaces = activeSurfaces,
        modifier = modifier,
    )
}

@Composable
internal fun A2uiSampleContent(
    activeSurfaces: List<A2uiSurfaceModel>,
    modifier: Modifier = Modifier,
) {
    MaterialTheme {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (activeSurfaces.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    activeSurfaces.forEach { surfaceModel ->
                        A2uiSurface(
                            surfaceModel = surfaceModel,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun A2uiSampleScreenPreview() {
    val context = LocalContext.current
    val previewEngine = remember(context) {
        A2uiMessageProcessor(catalogs = listOf(createMaterialA2uiBasicCatalog(context)))
    }
    val activeSurfaces by previewEngine.activeSurfaces.collectAsState()

    LaunchedEffect(previewEngine) {
        launchProcessorWithMockStream(previewEngine)
    }

    A2uiSampleContent(activeSurfaces = activeSurfaces)
}

private suspend fun launchProcessorWithMockStream(
    engine: androidx.a2ui.model.processor.A2uiMessageProcessor
) {
    val parser = A2uiMessageParser()
    A2uiSampleMockStream.messages.forEach { rawJson ->
        engine.processMessage(parser.parse(rawJson))
    }
    engine.collectMessages()
}
