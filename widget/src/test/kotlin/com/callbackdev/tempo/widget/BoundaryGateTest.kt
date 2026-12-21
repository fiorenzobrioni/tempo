package com.callbackdev.tempo.widget

import com.callbackdev.tempo.widget.refresh.BoundaryGate
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The two alarms armed on one boundary make one repaint, and never cost the date its turn. */
class BoundaryGateTest {
    private val gate = BoundaryGate()
    private val midnight = 1_000_000_000L

    @Test
    fun `two alarms delivered together repaint once`() {
        assertThat(gate.opens(midnight, now = midnight + 500, elapsed = 10_000)).isTrue()
        assertThat(gate.opens(midnight, now = midnight + 520, elapsed = 10_020)).isFalse()
    }

    @Test
    fun `the next boundary repaints, however close`() {
        assertThat(gate.opens(midnight, now = midnight + 500, elapsed = 10_000)).isTrue()
        assertThat(gate.opens(midnight + 5_000, now = midnight + 5_100, elapsed = 14_600)).isTrue()
    }

    @Test
    fun `an alarm a moment early does not shut the gate on its own boundary`() {
        assertThat(gate.opens(midnight, now = midnight - 3, elapsed = 10_000)).isTrue()
        assertThat(gate.opens(midnight, now = midnight + 5_000, elapsed = 15_003)).isTrue()
    }

    @Test
    fun `a clock set back meets the same boundary again`() {
        assertThat(gate.opens(midnight, now = midnight + 500, elapsed = 10_000)).isTrue()
        assertThat(gate.opens(midnight, now = midnight + 500, elapsed = 3_610_000)).isTrue()
    }
}
