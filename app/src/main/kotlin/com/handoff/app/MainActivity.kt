package com.handoff.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.handoff.app.blindtime.BlindTimeScreen
import com.handoff.app.blindtime.BlindTimeViewModel
import com.handoff.app.contact.ContactScreen
import com.handoff.app.contact.ContactViewModel
import com.handoff.app.core.di.handoffViewModelFactory
import com.handoff.app.core.theme.HandoffTheme
import com.handoff.app.forehead.ForeheadScreen
import com.handoff.app.forehead.ForeheadViewModel
import com.handoff.app.hub.HomeHubScreen
import com.handoff.app.hub.HomeHubViewModel
import com.handoff.app.impostor.ImpostorScreen
import com.handoff.app.impostor.ImpostorViewModel
import com.handoff.app.navigation.HandoffRoute
import com.handoff.app.sayathing.SayAThingScreen
import com.handoff.app.sayathing.SayAThingViewModel
import com.handoff.app.spectrum.SpectrumScreen
import com.handoff.app.spectrum.SpectrumViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        val container = (application as HandoffApp).container
        setContent {
            HandoffTheme {
                HandoffNavRoot(container = container)
            }
        }
    }
}

@Composable
private fun HandoffNavRoot(container: AppContainer) {
    val backStack = rememberNavBackStack(HandoffRoute.HomeHub)

    fun pushFromHub(route: HandoffRoute) {
        if (backStack.lastOrNull() == HandoffRoute.HomeHub) {
            backStack.add(route)
        }
    }

    fun popCurrent(expected: HandoffRoute) {
        if (backStack.lastOrNull() == expected && backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<HandoffRoute.HomeHub> {
                val vm: HomeHubViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        HomeHubViewModel(
                            preferencesRepository = container.preferencesStore,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                HomeHubScreen(
                    viewModel = vm,
                    onSelectGame = { route -> pushFromHub(route) },
                )
            }
            entry<HandoffRoute.SayAThing> {
                val vm: SayAThingViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        SayAThingViewModel(
                            wordRepository = container.wordRepository,
                            preferencesRepository = container.preferencesStore,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                SayAThingScreen(
                    viewModel = vm,
                    clock = container.monotonicClock,
                    onBack = { popCurrent(HandoffRoute.SayAThing) },
                )
            }
            entry<HandoffRoute.Contact> {
                val vm: ContactViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        ContactViewModel(
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                ContactScreen(
                    viewModel = vm,
                    clock = container.monotonicClock,
                    onBack = { popCurrent(HandoffRoute.Contact) },
                )
            }
            entry<HandoffRoute.Impostor> {
                val vm: ImpostorViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        ImpostorViewModel(
                            wordRepository = container.wordRepository,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                ImpostorScreen(
                    viewModel = vm,
                    clock = container.monotonicClock,
                    onBack = { popCurrent(HandoffRoute.Impostor) },
                )
            }
            entry<HandoffRoute.BlindTime> {
                val vm: BlindTimeViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        BlindTimeViewModel(
                            wordRepository = container.wordRepository,
                            preferencesRepository = container.preferencesStore,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                BlindTimeScreen(
                    viewModel = vm,
                    clock = container.monotonicClock,
                    onBack = { popCurrent(HandoffRoute.BlindTime) },
                )
            }
            entry<HandoffRoute.Forehead> {
                val vm: ForeheadViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        ForeheadViewModel(
                            wordRepository = container.wordRepository,
                            clock = container.monotonicClock,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                ForeheadScreen(
                    viewModel = vm,
                    clock = container.monotonicClock,
                    onBack = { popCurrent(HandoffRoute.Forehead) },
                )
            }
            entry<HandoffRoute.Spectrum> {
                val vm: SpectrumViewModel = viewModel(
                    factory = handoffViewModelFactory {
                        SpectrumViewModel(
                            wordRepository = container.wordRepository,
                            soundPlayer = container.audioEngine,
                            hapticPlayer = container.hapticEngine,
                        )
                    },
                )
                SpectrumScreen(
                    viewModel = vm,
                    onBack = { popCurrent(HandoffRoute.Spectrum) },
                )
            }
        },
    )
}
