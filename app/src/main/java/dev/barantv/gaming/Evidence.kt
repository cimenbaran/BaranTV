package dev.barantv.gaming

/** The 60 Mbps run is a validation step, never a fifth saved preset. */
enum class Trial(val profile: Profile, val rate: Int = profile.mbps) {
    BASELINE(Profile.PERFORMANCE),
    QHD(Profile.BALANCED),
    UHD(Profile.QUALITY),
    CHECK_60(Profile.QUALITY, 60),
    HIGH(Profile.MAXIMUM);

    val label get() = "${profile.height}p60 · $rate Mbps"
}

enum class Finding { APPLIED, STABLE, FAILED, CLEAR }

data class Observation(val trial: Trial, val finding: Finding)

/**
 * Owner reports for this validation window only. Never infer application from a
 * profile choice, nor infer any measured FPS or codec from a stability report.
 */
data class Evidence(
    val applied: Trial? = null,
    val stable: List<Trial> = emptyList(),
    val failed: Trial? = null
) {
    val next get() = Trial.entries.getOrNull(stable.size)
    val appliedLabel get() = applied?.let { "Owner confirmed · ${it.label}" } ?: "Unconfirmed"

    fun canRequest(profile: Profile) = profile != Profile.MAXIMUM || Trial.CHECK_60 in stable

    fun summary(profile: Profile): String = when {
        failed?.profile == profile -> "Failed at ${failed.rate} Mbps · owner report"
        !canRequest(profile) -> "Requires stable 4K at 60 Mbps"
        stable.any { it.profile == profile } ->
            "Stable at ${stable.last { it.profile == profile }.rate} Mbps · owner report"
        else -> "Unverified"
    }

    fun record(observation: Observation): Evidence {
        val (trial, finding) = observation
        if (finding == Finding.CLEAR) return Evidence()
        if (trial.ordinal > stable.size) return this
        return when (finding) {
            Finding.APPLIED -> copy(applied = trial)
            Finding.STABLE -> if (applied == trial && trial == next) {
                copy(stable = stable + trial, failed = null)
            } else this
            Finding.FAILED -> copy(stable = stable.take(trial.ordinal), failed = trial)
            Finding.CLEAR -> Evidence()
        }
    }
}
