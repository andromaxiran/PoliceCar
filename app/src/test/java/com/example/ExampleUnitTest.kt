package com.example

import com.example.data.local.VehicleStateEntity
import com.example.data.local.VehicleWithState
import com.example.data.model.DialogueCue
import com.example.data.model.GameCatalog
import com.example.data.model.MissionsCatalog
import com.example.game.ChaseAudioCallback
import com.example.game.ChasePhase
import com.example.game.ChaseSimulation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun missionsCatalog_hasThirtyValidMissions() {
        val missions = MissionsCatalog.allMissions
        assertEquals(30, missions.size)
        missions.forEachIndexed { idx, mission ->
            assertEquals(idx + 1, mission.number)
            assertTrue(mission.titleFa.isNotBlank())
            assertTrue(mission.briefingCue.textFa.isNotBlank())
            assertTrue(mission.rewardCoins > 0)
        }
    }

    @Test
    fun catalog_hasSixPoliceVehiclesIncludingBenzAndSamand() {
        assertEquals(6, GameCatalog.policeVehicles.size)
        assertEquals(6, GameCatalog.liveries.size)
        assertEquals(0, GameCatalog.policeVehicles.first().unlockPrice)
        assertTrue(GameCatalog.policeVehicles.any { it.id == "samand_saaegheh" })
        assertTrue(GameCatalog.policeVehicles.any { it.id == "benz_elegance_police" })
    }

    @Test
    fun chaseSimulation_advancesTriggersCloseCalloutAndRamsSuspect() {
        var closeCalloutTriggered = false
        val callback = object : ChaseAudioCallback {
            override fun onCollision(heavy: Boolean) = Unit
            override fun onSuspectRam(critical: Boolean) = Unit
            override fun onNearMiss() = Unit
            override fun onNitroStart() = Unit
            override fun onCloseToSuspect() { closeCalloutTriggered = true }
            override fun onDialogueCue(cue: DialogueCue) = Unit
            override fun onMissionWin() = Unit
            override fun onMissionFail() = Unit
            override fun updateContinuousAudio(speedRatio: Float, nitroActive: Boolean, sirenActive: Boolean, intensity: Float) = Unit
        }

        val mission = MissionsCatalog.getMission(1)
        val car = VehicleWithState(
            def = GameCatalog.policeVehicles.first { it.id == "benz_elegance_police" },
            state = VehicleStateEntity("benz_elegance_police", unlocked = true),
        )
        val sim = ChaseSimulation(
            mission = mission,
            playerVehicle = car,
            bodyColorHex = 0xFFFFFF,
            stripeColorHex = 0x0A4D3C,
            cameraShakeEnabled = true,
            audioCallback = callback,
        )
        assertEquals(ChasePhase.COUNTDOWN, sim.phase)

        // Advance past countdown + cooldown
        repeat(80) { sim.step(0.04f) }
        assertEquals(ChasePhase.ACTIVE, sim.phase)

        // Approach within 20m to verify random police audio trigger, then ram
        sim.nitroPressed = true
        val initialHp = sim.suspectHp
        sim.playerX = sim.suspectX
        sim.playerZ = sim.suspectZ - 12f
        sim.step(0.02f)
        assertTrue("Expected onCloseToSuspect when closing in on suspect", closeCalloutTriggered)

        sim.playerZ = sim.suspectZ - 1.5f
        sim.playerSpeedMs = sim.suspectSpeedMs + 18f
        sim.step(0.02f)
        assertTrue("Expected suspect HP to drop after ramming", sim.suspectHp < initialHp)

        // Verify road curves, elevation changes, and obstacles exist
        assertTrue("Expected road obstacles to spawn", sim.obstacles.isNotEmpty())
        val h1 = sim.roadHeightAt(20f)
        val h2 = sim.roadHeightAt(110f)
        assertTrue("Expected varied hill elevations along highway", kotlin.math.abs(h1 - h2) > 1.5f)
        val c1 = sim.roadCurveAt(30f)
        val c2 = sim.roadCurveAt(120f)
        assertTrue("Expected road curves along highway", kotlin.math.abs(c1 - c2) > 1.0f)

        // Verify suspect emits fire/smoke when damaged below 65% HP
        sim.suspectHp = mission.suspectMaxHp * 0.4f
        sim.sparks.clear()
        repeat(15) { sim.step(0.02f) }
        assertTrue("Expected fire/smoke behind damaged suspect car", sim.sparks.any { it.isFlame || it.isSmoke })
    }
}
