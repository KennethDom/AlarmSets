package com.app.alarmsets

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertTrue
import org.junit.Test

/** Decisión D1: la dirección de dependencias se comprueba sola. */
class ArchitectureTest {
    private val files = Konsist.scopeFromProduction().files

    private fun violations(pkg: String, forbidden: List<String>) =
        files.filter { it.packagee?.name?.startsWith("com.app.alarmsets.$pkg") == true }
            .flatMap { f -> f.imports.filter { i -> forbidden.any { i.name.startsWith(it) } }.map { "${f.name}: ${it.name}" } }

    @Test fun engineIsPureKotlin() {
        val bad = violations(
            "engine",
            listOf("com.app.alarmsets.data", "com.app.alarmsets.platform", "com.app.alarmsets.ui",
                "com.app.alarmsets.games", "com.app.alarmsets.designs", "android.", "androidx.", "dagger."),
        )
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun platformDoesNotKnowScreens() {
        val bad = violations(
            "platform",
            listOf("com.app.alarmsets.ui", "com.app.alarmsets.games", "com.app.alarmsets.designs", "com.app.alarmsets.data"),
        )
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun sanityTheScopeSeesTheCode() {
        assertTrue(files.any { it.packagee?.name == "com.app.alarmsets.engine" })
    }
}
