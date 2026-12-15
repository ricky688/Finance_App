package com.example.vibefinance.util

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GitHubUpdateCheckerTest {
    private val phoneApk = "VibeFinance-1.6.20-233-release.apk"

    @Test
    fun usesNumericVersionCodeAndLinksToTheOfficialTag() {
        val json = release(phoneApk)
        val update = GitHubUpdateChecker.interpret(json, 232) as GitHubUpdateResult.Available

        assertEquals("1.6.20", update.version)
        assertEquals("Release notes", update.notes)
        assertEquals("https://github.com/ricky688/Finance_App/releases/tag/v1.6.20", update.page.toString())
        val currentSame = GitHubUpdateChecker.interpret(json, 233) as GitHubUpdateResult.Current
        assertEquals("1.6.20", currentSame.version)
        assertEquals("Release notes", currentSame.notes)
        val currentNewer = GitHubUpdateChecker.interpret(json, 242) as GitHubUpdateResult.Current
        assertEquals("Release notes", currentNewer.notes)
    }

    @Test
    fun rejectsDraftsAndPrereleasesEvenWhenTheyHaveAValidPhoneApk() {
        assertEquals(GitHubUpdateResult.NoStableRelease, GitHubUpdateChecker.interpret(release(phoneApk, draft = true), 232))
        assertEquals(GitHubUpdateResult.NoStableRelease, GitHubUpdateChecker.interpret(release(phoneApk, prerelease = true), 232))
    }

    @Test
    fun rejectsMissingAmbiguousOrInconsistentPhoneMetadata() {
        val invalid = listOf(
            "invalid JSON",
            release(),
            release("VibeFinance-1.6.20-release.apk"),
            release("VibeFinance-1.6.20-0-release.apk"),
            release("VibeFinance-1.6.20-9999999999-release.apk"),
            release("VibeFinance-1.6.19-233-release.apk"),
            release(phoneApk, "VibeFinance-1.6.20-234-release.apk")
        )
        invalid.forEach { assertEquals(GitHubUpdateResult.InvalidRelease, GitHubUpdateChecker.interpret(it, 232)) }
    }

    @Test
    fun resolvesPlayBeforeTheDistributionFlagAndKeepsUnknownSideloadsSeparate() {
        assertEquals(AppUpdateChannel.PLAY, appUpdateChannel("com.android.vending", true))
        assertEquals(AppUpdateChannel.PLAY, appUpdateChannel("com.android.vending", false))
        assertEquals(AppUpdateChannel.GITHUB, appUpdateChannel(null, true))
        assertEquals(AppUpdateChannel.UNKNOWN, appUpdateChannel("com.android.shell", false))
        assertEquals(AppUpdateChannel.UNKNOWN, appUpdateChannel(null, false))
    }

    private fun release(vararg phoneAssets: String, draft: Boolean = false, prerelease: Boolean = false): String {
        val assets = JSONArray()
        for (name in listOf("VibeFinance-1.6.20-233-release.aab", "VibeFinance-Wear-1.6.20-233-release.apk") + phoneAssets) {
            assets.put(JSONObject().put("name", name))
        }
        return JSONObject()
            .put("tag_name", "v1.6.20")
            .put("draft", draft)
            .put("prerelease", prerelease)
            .put("assets", assets)
            .put("body", "Release notes")
            .put("html_url", "https://example.com/untrusted-link")
            .toString()
    }
}
