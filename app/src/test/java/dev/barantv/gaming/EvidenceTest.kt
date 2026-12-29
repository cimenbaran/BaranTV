package dev.barantv.gaming

import org.junit.Assert.*
import org.junit.Test

class EvidenceTest {
    @Test fun requestedSettingsAreSeparateFromManualEvidence() {
        val library = Library()
        val evidence = Evidence()
        assertEquals(Profile.PERFORMANCE, library.requested)
        assertEquals(listOf(20, 30, 40, 80), Profile.entries.map { it.mbps })
        assertEquals(listOf(1080, 1440, 2160, 2160), Profile.entries.map { it.height })
        assertEquals(Profile.QUALITY, library.applyEdit(GamingEvent.Request(Profile.QUALITY)).requested)
        assertNull(evidence.applied)
        assertEquals("Unverified", evidence.summary(Profile.QUALITY))
        assertEquals(evidence, evidence.record(Observation(Trial.BASELINE, Finding.STABLE)))
        val configured = evidence.record(Observation(Trial.BASELINE, Finding.APPLIED))
        assertEquals(Trial.BASELINE, configured.applied)
        assertTrue(configured.stable.isEmpty())
    }

    @Test fun requireEarlierStableTestsIncluding60BeforeMaximum() {
        assertEquals(listOf(20, 30, 40, 60, 80), Trial.entries.map { it.rate })
        var evidence = Evidence()
        for (trial in Trial.entries) {
            assertEquals(trial, evidence.next)
            assertEquals(trial == Trial.HIGH, evidence.canRequest(Profile.MAXIMUM))
            if (trial != Trial.HIGH) {
                assertEquals(evidence, evidence.record(Observation(Trial.HIGH, Finding.APPLIED)))
                assertEquals(evidence, evidence.record(Observation(Trial.HIGH, Finding.STABLE)))
            }
            evidence = evidence.record(Observation(trial, Finding.APPLIED))
                .record(Observation(trial, Finding.STABLE))
        }
        assertNull(evidence.next)
        assertTrue(evidence.summary(Profile.MAXIMUM).contains("owner report"))
        val failure = evidence.record(Observation(Trial.UHD, Finding.FAILED))
        assertEquals(Trial.UHD, failure.next)
        assertFalse(failure.canRequest(Profile.MAXIMUM))
        assertTrue(failure.summary(Profile.QUALITY).startsWith("Failed"))
        assertEquals(Evidence(), failure.record(Observation(Trial.BASELINE, Finding.CLEAR)))
    }
}
