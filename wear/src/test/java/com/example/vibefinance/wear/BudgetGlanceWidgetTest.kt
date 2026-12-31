package com.example.vibefinance.wear

import android.annotation.SuppressLint
import android.content.Context
import androidx.glance.wear.core.ContainerInfo
import androidx.glance.wear.core.WearWidgetParams
import androidx.glance.wear.core.WidgetInstanceId
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@SuppressLint("RestrictedApi")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BudgetGlanceWidgetTest {

    @Test
    fun provideWidgetData_serializesSmallAndLargeRemoteComposeDocuments() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val widget = BudgetGlanceWidget()
        for (containerType in listOf(
            ContainerInfo.CONTAINER_TYPE_SMALL,
            ContainerInfo.CONTAINER_TYPE_LARGE,
        )) {
            val params = WearWidgetParams(
                instanceId = WidgetInstanceId(namespace = "vibefinance_test", id = containerType),
                containerType = containerType,
                widthDp = if (containerType == ContainerInfo.CONTAINER_TYPE_LARGE) 232f else 224f,
                heightDp = if (containerType == ContainerInfo.CONTAINER_TYPE_LARGE) 144f else 84f,
                horizontalPaddingDp = 8f,
                verticalPaddingDp = 8f,
                cornerRadiusDp = 16f,
            )
            val data = widget.provideWidgetData(context, params)
            val rawContent = data.captureRawContent(context, params)
            assertNotNull(rawContent.rcDocument)
            assertTrue(rawContent.rcDocument.isNotEmpty())
        }
    }

    @Test
    fun wearTypography_usesGoogleSansFlexAcrossAllRoles() {
        assertTrue(VibeWearTypography.bodyMedium.fontFamily === WearGoogleSansFlexFontFamily)
        assertTrue(VibeWearTypography.labelLarge.fontFamily === WearGoogleSansFlexFontFamily)
        assertTrue(VibeWearTypography.arcMedium.fontFamily === WearGoogleSansFlexFontFamily)
        assertTrue(VibeWearTypography.displayLarge.fontFamily === WearGoogleSansFlexDisplayFontFamily)
        assertTrue(VibeWearTypography.numeralLarge.fontFamily === WearGoogleSansFlexDisplayFontFamily)
        assertTrue(VibeWearTypography.numeralSmall.fontFamily === WearGoogleSansFlexDisplayFontFamily)
    }
}
