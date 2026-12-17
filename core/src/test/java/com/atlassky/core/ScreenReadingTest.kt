package com.atlassky.core

import org.junit.Assert.*
import org.junit.Test

class ScreenReadingTest {
    @Test fun labelsAreDataAndPositionsAreRelative() {
        val screen = ScreenReading.from(listOf(Label("abrir Mapas", .12f, .1f),
            Label("Avançar", .8f, .8f), Label("avançar agora", .5f, .4f)))!!
        assertEquals("Topo · esquerda", screen.find(null).first().region)
        assertEquals(listOf("Base · direita", "Meio · centro"), screen.find("AVANCAR").map { it.region })
        assertTrue(screen.find("comprar").isEmpty())
    }
    @Test fun skipSensitiveScreensAndBoundOutput() {
        val lines = List(80) { Label("a".repeat(200), .5f, .5f) }
        assertNull(ScreenReading.from(lines + Label("Código de verificação", .5f, .5f)))
        val result = ScreenReading.from(lines)!!
        assertEquals(40, result.labels.size)
        assertEquals(120, result.labels.first().text.length)
    }
}
