package ru.course.cityservices.ui.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.course.cityservices.core.AppActions
import ru.course.cityservices.domain.*

@Suppress("UNCHECKED_CAST")
fun <T : ViewModel> screenFactory(create: () -> T): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
    override fun <V : ViewModel> create(modelClass: Class<V>): V = create() as V
}

data class LoginUiState(val loading: Boolean = false, val error: String? = null, val loggedIn: Boolean = false)
class LoginViewModel(private val actions: AppActions) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()
    fun login(username: String, password: String) = viewModelScope.launch {
        _state.value = LoginUiState(loading = true)
        val result = actions.login(username, password)
        _state.value = LoginUiState(error = result.exceptionOrNull()?.message, loggedIn = result.isSuccess)
    }
}

data class ServicesUiState(val loading: Boolean = true, val services: List<Service> = emptyList(), val error: String? = null, val unread: Int = 0)
class ServicesViewModel(private val actions: AppActions) : ViewModel() {
    private val _state = MutableStateFlow(ServicesUiState())
    val state = _state.asStateFlow()
    init {
        actions.session.current?.let { user ->
            viewModelScope.launch { actions.notifications.observeForUser(user.userId).collect { notices ->
                _state.update { it.copy(unread = notices.count { notice -> !notice.isRead }) }
            } }
        }
        viewModelScope.launch {
            try { _state.update { it.copy(services = actions.catalog(), loading = false) } }
            catch (_: Exception) { _state.update { it.copy(error = "Не удалось загрузить каталог услуг", loading = false) } }
        }
    }
}

data class RequestsUiState(val requests: List<ServiceRequest> = emptyList(), val loading: Boolean = false, val filter: String = "Все", val error: String? = null) {
    val visible get() = requests.filter { filter == "Все" || it.status.title == filter }.sortedByDescending { it.createdAt }
}
class RequestsViewModel(private val actions: AppActions) : ViewModel() {
    private val _state = MutableStateFlow(RequestsUiState())
    val state = _state.asStateFlow()
    init {
        actions.session.current?.let { user -> viewModelScope.launch {
            actions.requests.observeForUser(user.userId).collect { rows -> _state.update { it.copy(requests = rows) } }
        } }
        refresh()
    }
    fun filter(value: String) { _state.update { it.copy(filter = value) } }
    fun refresh() = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = null) }
        try { actions.refresh() } catch (_: Exception) { _state.update { it.copy(error = "Не удалось обновить заявки") } }
        _state.update { it.copy(loading = false) }
    }
}

data class NotificationsUiState(val notices: List<Notice> = emptyList())
class NotificationsViewModel(private val actions: AppActions) : ViewModel() {
    private val _state = MutableStateFlow(NotificationsUiState())
    val state = _state.asStateFlow()
    init { actions.session.current?.let { user -> viewModelScope.launch {
        actions.notifications.observeForUser(user.userId).collect { rows -> _state.value = NotificationsUiState(rows) }
    } } }
    fun markRead(id: Long) { actions.session.current?.let { user -> viewModelScope.launch { actions.notifications.markRead(id, user.userId) } } }
}

data class DetailUiState(val service: Service? = null, val sending: Boolean = false, val error: String? = null, val created: Boolean = false)
class ServiceDetailViewModel(private val actions: AppActions, private val serviceId: Long) : ViewModel() {
    private val _state = MutableStateFlow(DetailUiState())
    val state = _state.asStateFlow()
    init { viewModelScope.launch {
        try { _state.update { it.copy(service = actions.catalog().firstOrNull { service -> service.id == serviceId }) } }
        catch (_: Exception) { _state.update { it.copy(error = "Не удалось загрузить услугу") } }
    } }
    fun create(comment: String, address: String) = viewModelScope.launch {
        _state.update { it.copy(sending = true, error = null) }
        val result = actions.create(serviceId, comment, address)
        _state.update { it.copy(sending = false, error = result.exceptionOrNull()?.message, created = result.isSuccess) }
    }
}
