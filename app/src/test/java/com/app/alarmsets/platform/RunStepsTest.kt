package com.app.alarmsets.platform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** Los receptores: un paso que falla (sonar, reinicio) no impide el siguiente (reprogramar). */
class RunStepsTest {
    @Test fun failedStepStillRunsTheNextOneAndIsLogged() = runTest {
        val ran = mutableListOf<String>()
        val errors = mutableListOf<Exception>()
        runSteps(
            listOf(
                { ran += "onFire"; error("disco lleno") },
                { ran += "reconcile" },
            ),
        ) { errors += it }
        assertEquals(listOf("onFire", "reconcile"), ran)
        assertEquals(listOf("disco lleno"), errors.map { it.message })
    }

    @Test fun failingLogDoesNotStopTheNextStep() = runTest {
        val ran = mutableListOf<String>()
        runSteps(listOf({ error("onBoot") }, { ran += "reconcile" })) { error("registro roto") }
        assertEquals(listOf("reconcile"), ran)
    }

    @Test fun cancellationIsNotSwallowed() = runTest {
        val ran = mutableListOf<String>()
        val outcome = try {
            runSteps(listOf({ throw CancellationException("cancelado") }, { ran += "no debe correr" })) {}
            "terminó"
        } catch (e: CancellationException) {
            "cancelado"
        }
        assertEquals("cancelado", outcome)
        assertEquals(emptyList<String>(), ran)
    }
}
