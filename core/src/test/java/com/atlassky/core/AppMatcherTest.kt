package com.atlassky.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppMatcherTest {
    private val chess = LaunchableApp("com.chess", "com.chess.Home", "Chess.com")
    private val clock = LaunchableApp("com.clock", "com.clock.Main", "Chess Clock")
    private val youtube = LaunchableApp("com.youtube", "com.youtube.Home", "YouTube")
    private val camera = LaunchableApp("com.camera", "com.camera.Main", "Câmera")

    @Test fun matchesExactNameRegardlessOfCaseAndPunctuation() {
        assertEquals(listOf(chess), AppMatcher.find("CHESS.COM", listOf(clock, chess)))
    }
    @Test fun exactMatchWinsOverPartialMatches() {
        assertEquals(listOf(chess), AppMatcher.find("chess.com", listOf(chess, clock)))
    }
    @Test fun displaysMultipleSimilarAppsForChoice() {
        assertEquals(listOf(clock, chess), AppMatcher.find("chess", listOf(chess, clock)))
    }
    @Test fun matchesAccentsWithoutAnAccentInTheQuery() {
        assertEquals(listOf(camera), AppMatcher.find("camera", listOf(camera, chess)))
    }
    @Test fun findsWordBeginnings() {
        assertEquals(listOf(clock), AppMatcher.find("clock", listOf(clock, chess)))
    }
    @Test fun doesNotReturnUnrelatedApps() {
        assertTrue(AppMatcher.find("spotify", listOf(chess, youtube)).isEmpty())
    }
    @Test fun blankQueryDoesNotMatchEverything() {
        assertTrue(AppMatcher.find("   ", listOf(chess, youtube)).isEmpty())
    }
    @Test fun duplicateLauncherActivitiesAreRemoved() {
        assertEquals(listOf(chess), AppMatcher.find("chess.com", listOf(chess, chess)))
    }
    @Test fun neverMatchesPackageNameAlone() {
        assertTrue(AppMatcher.find("com.youtube", listOf(youtube)).isEmpty())
    }
    @Test fun rejectsInvalidCatalogEntries() {
        val invalid = LaunchableApp("", "Other", "Chess.com")
        assertEquals(listOf(chess), AppMatcher.find("Chess.com", listOf(invalid, chess)))
    }
}
