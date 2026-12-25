package com.example

import com.example.data.AppRepository
import com.example.data.DateUtils
import com.example.data.GamificationCatalog
import com.example.data.local.WorkoutSessionEntity
import com.example.engine.JumpCounterStateMachine
import com.example.engine.PoseFrameData
import com.example.engine.PosePoint
import com.example.engine.TrackingStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JumpCounterStateMachineTest {

    private fun frame(tsMs: Long, verticalOffsetPx: Float, confidence: Float = 0.95f): PoseFrameData {
        // Standing body height = 400px (shoulderY=150, hipY=300, ankleY=550)
        // Jumping UP subtracts from Y
        val shoulderY = 150f - verticalOffsetPx
        val hipY = 300f - verticalOffsetPx
        val ankleY = 550f - verticalOffsetPx
        val noseY = 95f - verticalOffsetPx
        return PoseFrameData(
            timestampMs = tsMs,
            imageWidth = 480,
            imageHeight = 640,
            nose = PosePoint(240f, noseY, confidence),
            leftShoulder = PosePoint(200f, shoulderY, confidence),
            rightShoulder = PosePoint(280f, shoulderY, confidence),
            leftHip = PosePoint(210f, hipY, confidence),
            rightHip = PosePoint(270f, hipY, confidence),
            leftAnkle = PosePoint(215f, ankleY, confidence),
            rightAnkle = PosePoint(265f, ankleY, confidence),
            leftKnee = PosePoint(215f, (hipY + ankleY) / 2f, confidence),
            rightKnee = PosePoint(265f, (hipY + ankleY) / 2f, confidence),
            leftElbow = null,
            rightElbow = null,
            leftWrist = null,
            rightWrist = null
        )
    }

    @Test
    fun standingStillProducesZeroJumps() {
        val sm = JumpCounterStateMachine()
        var count = 0
        var ts = 0L
        repeat(100) {
            val res = sm.processFrame(frame(ts, verticalOffsetPx = (it % 3) * 1.5f))
            if (res.jumpDetected) count++
            ts += 50L
        }
        assertEquals(0, count)
    }

    @Test
    fun realPeriodicJumpsAreCountedAccurately() {
        val sm = JumpCounterStateMachine()
        // Calibrate standing baseline
        var ts = 0L
        repeat(10) {
            sm.processFrame(frame(ts, 0f))
            ts += 40L
        }
        // Simulate 5 crisp jumps (each ~440ms cycle, 34px peak lift on 400px height = 8.5%!)
        val waveform = listOf(0f, 10f, 26f, 36f, 34f, 20f, 4f, 0f, 0f, 0f, 0f)
        var detected = 0
        repeat(5) {
            for (dy in waveform) {
                val res = sm.processFrame(frame(ts, dy))
                if (res.jumpDetected) detected++
                ts += 40L
            }
        }
        assertEquals(5, detected)

        // Stop jumping for 4 seconds -> must NOT auto-count & status becomes IDLE
        var lastStatus = TrackingStatus.JUMPING
        repeat(80) {
            val res = sm.processFrame(frame(ts, 0f))
            assertFalse(res.jumpDetected)
            lastStatus = res.status
            ts += 50L
        }
        assertEquals(TrackingStatus.IDLE, lastStatus)
    }

    @Test
    fun missingPersonDoesNotCount() {
        val sm = JumpCounterStateMachine()
        val res = sm.processFrame(frame(100L, 40f, confidence = 0.1f))
        assertFalse(res.jumpDetected)
        assertEquals(TrackingStatus.NO_PERSON, res.status)
        assertFalse(res.fullBodyVisible)
    }

    @Test
    fun levelResolutionAndStatsCalculation() {
        assertEquals("Người mới", GamificationCatalog.resolveLevel(0).title)
        assertEquals("Chăm chỉ", GamificationCatalog.resolveLevel(500).title)
        assertEquals("Năng động", GamificationCatalog.resolveLevel(1500).title)
        assertEquals("Siêu nhí", GamificationCatalog.resolveLevel(4000).title)
        assertEquals("Nhà vô địch nhảy dây", GamificationCatalog.resolveLevel(10000).title)

        val today = DateUtils.todayEpochDay()
        val workouts = listOf(
            WorkoutSessionEntity(1, today, 1L, 200, 2, 2, 400, 300, 80, 200),
            WorkoutSessionEntity(2, today - 1, 2L, 300, 1, 1, 300, 200, 70, 300)
        )
        val summary = AppRepository.computeStats(workouts)
        assertEquals(400, summary.todayJumps)
        assertEquals(700, summary.totalJumps)
        assertEquals(300, summary.bestSetJumps)
        assertEquals(2, summary.streakDays)
        assertTrue(summary.weeklyActiveDays >= 1)
    }
}
