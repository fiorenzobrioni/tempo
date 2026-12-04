package com.callbackdev.tempo.core.domain.text

import com.callbackdev.tempo.core.model.NumericDateOrder.DAY_MONTH
import com.callbackdev.tempo.core.model.NumericDateOrder.MONTH_DAY
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** How a date of figures alone is read, from the pattern the reader's language writes one with. */
class NumericOrderTest {
    @Test
    fun `the day first, as Italy and Britain write it`() {
        assertThat(TextEvent.order("d/M")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("dd/MM")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("d.M.")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("dd.MM.")).isEqualTo(DAY_MONTH)
    }

    @Test
    fun `the month first, as the United States and Japan write it`() {
        assertThat(TextEvent.order("M/d")).isEqualTo(MONTH_DAY)
        assertThat(TextEvent.order("MM-dd")).isEqualTo(MONTH_DAY)
        assertThat(TextEvent.order("M. d.")).isEqualTo(MONTH_DAY)
        // A month that stands alone is written with its own letter.
        assertThat(TextEvent.order("L/d")).isEqualTo(MONTH_DAY)
    }

    @Test
    fun `words written into the pattern are not its fields`() {
        assertThat(TextEvent.order("d 'de' M")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("'Md' d/M")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("'day' M/d")).isEqualTo(MONTH_DAY)
    }

    @Test
    fun `a pattern that says neither is read with the day first`() {
        assertThat(TextEvent.order("")).isEqualTo(DAY_MONTH)
        assertThat(TextEvent.order("y")).isEqualTo(DAY_MONTH)
    }
}
