package com.callbackdev.tempo.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class FilledEventTest {
    @Test
    fun `what says the event carries none of the reader's words`() {
        val event = FilledEvent(
            title = "Cardiology visit",
            place = "San Luca Clinic",
            description = "Dear patient, your booking 482913 is confirmed.",
            begin = Instant.parse("2026-12-12T09:30:00Z"),
            end = Instant.parse("2026-12-12T10:30:00Z"),
        )

        val said = "$event"

        // A log line or an exception's message that names the event names its times alone.
        assertThat(said).doesNotContain("Cardiology")
        assertThat(said).doesNotContain("San Luca")
        assertThat(said).doesNotContain("482913")
        assertThat(said).contains("2026-12-12T09:30:00Z")
    }
}
