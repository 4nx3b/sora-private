package com.mochyy.mochymusic.ui.chrome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MaterialIndependenceTest {

    private val root = "src/main/kotlin/com/mochyy/mochymusic/ui/chrome/"

    private fun imports(pkg: String): List<String> =
        File(root + pkg).walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> f.readLines().filter { it.startsWith("import ") }.asSequence() }
            .toList()

    @Test
    fun acrylicStandsAlone() {
        val i = imports("acrylic")
        assertTrue(i.isNotEmpty())
        assertTrue(i.none { it.contains("ui.chrome.frosted") || it.contains("com.kyant.backdrop") })
    }

    @Test
    fun frostedStandsAlone() {
        val i = imports("frosted")
        assertTrue(i.isNotEmpty())
        assertTrue(i.none { it.contains("ui.chrome.acrylic") || it.contains("dev.chrisbanes.haze") })
    }

    @Test
    fun existingAcrylicUsersStayOnAcrylic() {
        assertEquals(ChromeMaterial.ACRYLIC, chromeMaterialOf("", acrylic = true, frosted = false, liquid = false))
        assertEquals(ChromeMaterial.FROSTED, chromeMaterialOf("", acrylic = true, frosted = true, liquid = false))
        assertEquals(ChromeMaterial.LIQUID, chromeMaterialOf("LIQUID", acrylic = true, frosted = false, liquid = false))
    }
}
