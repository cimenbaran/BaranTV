package dev.barantv

import dev.barantv.gaming.Gaming
import dev.barantv.gaming.GamingEvent
import dev.barantv.gaming.GamingState
import kotlinx.coroutines.flow.MutableStateFlow

/** Launcher-only scenarios must never enter Gaming as a side effect of moving header focus. */
internal object UnusedGaming : Gaming {
    override val state = MutableStateFlow(GamingState())
    override fun send(event: GamingEvent) = error("Unexpected Gaming navigation: $event")
}
