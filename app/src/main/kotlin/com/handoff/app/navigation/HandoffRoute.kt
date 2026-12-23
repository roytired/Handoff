package com.handoff.app.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface HandoffRoute : NavKey {
    @Serializable
    data object HomeHub : HandoffRoute

    @Serializable
    data object SayAThing : HandoffRoute

    @Serializable
    data object Contact : HandoffRoute

    @Serializable
    data object Impostor : HandoffRoute

    @Serializable
    data object BlindTime : HandoffRoute

    @Serializable
    data object Forehead : HandoffRoute

    @Serializable
    data object Spectrum : HandoffRoute
}
