package com.garnew.app.data.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseUpdaterTest {

    @Test
    fun selectBestGithubReleaseApk_prefersSignedGithubReleaseAndIgnoresGalaxyAndUnsigned() {
        val assets = listOf(
            GitHubAssetDto("garnew-v1.1.0-galaxy-release.apk", 9_000_000L, "https://example.com/galaxy.apk"),
            GitHubAssetDto("garnew-v1.1.0-github-release-unsigned.apk", 9_000_000L, "https://example.com/unsigned.apk"),
            GitHubAssetDto("garnew-v1.1.0-github-debug.apk", 12_000_000L, "https://example.com/debug.apk"),
            GitHubAssetDto("garnew-v1.1.0-release.apk", 9_100_000L, "https://example.com/generic.apk"),
            GitHubAssetDto("garnew-v1.1.0-github-release.apk", 9_200_000L, "https://example.com/github.apk")
        )

        val chosen = GitHubReleaseUpdater.selectBestGithubReleaseApk(assets)
        assertEquals("garnew-v1.1.0-github-release.apk", chosen?.name)
    }

    @Test
    fun selectBestGithubReleaseApk_fallsBackToSignedGenericReleaseApk() {
        val assets = listOf(
            GitHubAssetDto("garnew-v1.1.0-galaxy-release.apk", 9_000_000L, "https://example.com/galaxy.apk"),
            GitHubAssetDto("garnew-v1.1.0-release.apk", 9_100_000L, "https://example.com/generic.apk")
        )

        val chosen = GitHubReleaseUpdater.selectBestGithubReleaseApk(assets)
        assertEquals("garnew-v1.1.0-release.apk", chosen?.name)
    }

    @Test
    fun selectBestGithubReleaseApk_returnsNullWhenOnlyGalaxyOrUnsignedOrDebugExist() {
        val assets = listOf(
            GitHubAssetDto("garnew-v1.1.0-galaxy-release.apk", 9_000_000L, "https://example.com/galaxy.apk"),
            GitHubAssetDto("garnew-v1.1.0-github-release-unsigned.apk", 9_000_000L, "https://example.com/unsigned.apk"),
            GitHubAssetDto("garnew-v1.1.0-github-debug.apk", 12_000_000L, "https://example.com/debug.apk")
        )

        assertNull(GitHubReleaseUpdater.selectBestGithubReleaseApk(assets))
    }

    @Test
    fun compareSemVer_handlesLeadingVAndMultiDigitVersions() {
        assertTrue(GitHubReleaseUpdater.compareSemVer("v1.2.0", "1.1.9") > 0)
        assertTrue(GitHubReleaseUpdater.compareSemVer("v1.10.0", "v1.2.0") > 0)
        assertEquals(0, GitHubReleaseUpdater.compareSemVer("v1.0.0", "1.0.0"))
        assertTrue(GitHubReleaseUpdater.compareSemVer("1.0.0", "1.0.1") < 0)
    }
}
