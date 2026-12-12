package ru.course.cityservices

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import ru.course.cityservices.core.AppContainer
import ru.course.cityservices.ui.screen.*

sealed interface Route {
    data object Login : Route
    data object Services : Route
    data class Details(val serviceId: Long) : Route
    data object Requests : Route
    data object Notifications : Route
}

@Composable
fun CityServicesApp(container: AppContainer) {
    var route by remember { mutableStateOf<Route?>(null) }
    var sessionEpoch by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        route = if (container.session.restore() != null) Route.Services else Route.Login
    }
    DisposableEffect(owner, route) {
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && route != null && route != Route.Login) container.sync.start(scope)
        else container.sync.stop()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (route != null && route != Route.Login) container.sync.start(scope)
                Lifecycle.Event.ON_STOP -> container.sync.stop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    when (val current = route) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        Route.Login -> LoginScreen(container.actions, sessionEpoch) { route = Route.Services }
        Route.Services -> ServicesScreen(container.actions, sessionEpoch, onOpen = { route = Route.Details(it) },
            onRequests = { route = Route.Requests }, onNotifications = { route = Route.Notifications },
            onLogout = { scope.launch { container.sync.stop(); container.actions.logout(); sessionEpoch++; route = Route.Login } })
        is Route.Details -> ServiceDetailScreen(container.actions, sessionEpoch, current.serviceId,
            onBack = { route = Route.Services }, onCreated = { route = Route.Requests })
        Route.Requests -> RequestsScreen(container.actions, sessionEpoch) { route = Route.Services }
        Route.Notifications -> NotificationsScreen(container.actions, sessionEpoch) { route = Route.Services }
    }
}
