package dev.barantv.core

/**
 * Keep one instance per service. The caller supplies only window state changes,
 * using monotonic uptime for both the event and the decision.
 */
internal class HomeRedirectPolicy {
    private var lastEventMs = 0L
    private var lastEligibleMs = 0L
    private var lastRedirectMs: Long? = null
    private var redirectsInBurst = 0

    @Synchronized
    fun shouldRedirect(
        packageName: String?,
        className: String?,
        eventTimeMs: Long,
        nowMs: Long,
        interactive: Boolean,
        unlocked: Boolean,
        holdsHomeRole: Boolean,
        paused: Boolean,
        launcherFocusMs: Long = 0L
    ): Boolean {
        if (packageName != STOCK_PACKAGE || className != STOCK_ID.substringAfter('/')) return false
        if (eventTimeMs <= lastEventMs || eventTimeMs > nowMs || nowMs - eventTimeMs > MAX_AGE_MS) {
            return false
        }

        // A window observed during recovery or lock must never replay after it ends.
        lastEventMs = eventTimeMs
        if (!interactive || !unlocked || !holdsHomeRole || paused) return false

        // A new stock window after our own window gained focus can be a second
        // Home press. Only a settled return or a quiet interval resets the cap.
        val previous = lastRedirectMs
        val returned = previous != null && launcherFocusMs > previous &&
            launcherFocusMs < eventTimeMs && launcherFocusMs > lastEligibleMs
        if (eventTimeMs - lastEligibleMs >= QUIET_MS ||
            (returned && eventTimeMs - launcherFocusMs >= SETTLED_MS)
        ) redirectsInBurst = 0
        lastEligibleMs = eventTimeMs
        if (redirectsInBurst >= MAX_REDIRECTS) return false

        // Check when the window appeared so queueing cannot revive a bounce.
        if (!returned && previous != null && eventTimeMs - previous < COOLDOWN_MS) return false
        lastRedirectMs = nowMs
        redirectsInBurst++
        return true
    }

    private companion object {
        const val MAX_AGE_MS = 1_000L
        const val COOLDOWN_MS = 1_200L
        const val SETTLED_MS = 1_500L
        const val QUIET_MS = 5_000L
        const val MAX_REDIRECTS = 2
    }
}
