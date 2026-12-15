package com.example.vibefinance.ai.a2ui

import androidx.a2ui.compose.runtime.A2uiMessageParser
import androidx.a2ui.compose.ui.A2uiMessageProcessor
import androidx.a2ui.model.protocol.A2uiCreateSurfaceMessage
import androidx.a2ui.model.protocol.A2uiUpdateComponentsMessage
import androidx.a2ui.model.protocol.A2uiUpdateDataModelMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class A2uiSampleInitializationTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun mockV09StreamParsesAndInitializesCardTextFieldAndButtonSurface() = runTest(testDispatcher) {
        val parser = A2uiMessageParser()
        val parsed = A2uiSampleMockStream.messages.map { parser.parse(it) }
        assertEquals(3, parsed.size)
        assertTrue(parsed[0] is A2uiCreateSurfaceMessage)
        assertTrue(parsed[1] is A2uiUpdateDataModelMessage)
        assertTrue(parsed[2] is A2uiUpdateComponentsMessage)

        val components = (parsed[2] as A2uiUpdateComponentsMessage).components.map { it.type }
        assertTrue("Card" in components)
        assertTrue("TextField" in components)
        assertTrue("Button" in components)

        val processor = A2uiMessageProcessor(
            catalogs = listOf(createMaterialA2uiBasicCatalog(RuntimeEnvironment.getApplication()))
        )
        val collectJob = launch { processor.collectMessages() }
        parsed.forEach { processor.processMessage(it) }
        testDispatcher.scheduler.advanceUntilIdle()
        delay(50)

        assertEquals(listOf("a2ui_sample_surface"), processor.activeSurfaces.value.map { it.id })
        collectJob.cancel()
    }

    @Test
    fun viewModelInitializesAndExposesActiveSurfacesWithoutErrors() = runTest(testDispatcher) {
        val viewModel = A2uiViewModel(RuntimeEnvironment.getApplication())
        viewModel.ingestJsonStream(A2uiSampleMockStream.messages)
        testDispatcher.scheduler.advanceUntilIdle()
        delay(50)

        assertEquals(listOf("a2ui_sample_surface"), viewModel.activeSurfaces.value.map { it.id })
        assertNull(viewModel.lastReportedError.value)
    }
}
