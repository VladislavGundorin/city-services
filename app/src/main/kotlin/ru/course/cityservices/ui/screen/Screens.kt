package ru.course.cityservices.ui.screen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.course.cityservices.core.AppActions
import ru.course.cityservices.domain.ServiceRequest
import ru.course.cityservices.domain.RequestStatus
import ru.course.cityservices.domain.SyncState
import ru.course.cityservices.ui.component.StatusBadge
import ru.course.cityservices.ui.component.ServiceCard
import ru.course.cityservices.util.TimeFormat

@Composable
fun LoginScreen(actions: AppActions, epoch: Int, onLoggedIn: () -> Unit) {
    val vm: LoginViewModel = viewModel(key = "login-$epoch", factory = screenFactory { LoginViewModel(actions) })
    val state by vm.state.collectAsState()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    LaunchedEffect(state.loggedIn) { if (state.loggedIn) onLoggedIn() }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Городские услуги", style = MaterialTheme.typography.headlineMedium)
        Text("Личный кабинет жителя")
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(username, { username = it }, label = { Text("Имя пользователя") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text("Пароль") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = { vm.login(username, password) }, enabled = !state.loading, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.loading) "Выполняется вход…" else "Войти")
        }
        OutlinedButton(onClick = { username = "RUT"; password = "RUT" }, modifier = Modifier.fillMaxWidth()) { Text("Заполнить демо-доступ") }
        Text("Демо-доступ: RUT / RUT")
    }
}

@Composable
fun ServicesScreen(actions: AppActions, epoch: Int, onOpen: (Long) -> Unit, onRequests: () -> Unit, onNotifications: () -> Unit, onLogout: () -> Unit) {
    val vm: ServicesViewModel = viewModel(key = "services-$epoch", factory = screenFactory { ServicesViewModel(actions) })
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Здравствуйте, ${actions.session.current?.displayName.orEmpty()}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onLogout) { Text("Выйти") }
        }
        Text("Каталог городских услуг")
        Row {
            Button(onClick = onRequests, modifier = Modifier.weight(1f)) { Text("Мои заявки") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onNotifications, modifier = Modifier.weight(1f)) { Text(if (state.unread > 0) "Уведомления (${state.unread})" else "Уведомления") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        when {
            state.loading -> CircularProgressIndicator()
            state.services.isEmpty() -> Text("Каталог пуст")
            else -> LazyColumn { items(state.services, key = { it.id }) { service ->
                ServiceCard(service = service, onOpen = { onOpen(it.id) }, modifier = Modifier.padding(vertical = 6.dp))
            } }
        }
    }
}

@Composable
fun ServiceDetailScreen(actions: AppActions, epoch: Int, serviceId: Long, onBack: () -> Unit, onCreated: () -> Unit) {
    val vm: ServiceDetailViewModel = viewModel(key = "service-$epoch-$serviceId", factory = screenFactory { ServiceDetailViewModel(actions, serviceId) })
    val state by vm.state.collectAsState()
    var comment by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    LaunchedEffect(state.created) { if (state.created) onCreated() }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text(state.service?.title ?: "Загрузка услуги…", style = MaterialTheme.typography.headlineSmall)
        state.service?.let { Text(it.category); Text(it.description) }
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(comment, { comment = it }, label = { Text("Комментарий") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(address, { address = it }, label = { Text("Адрес (улица, дом)") }, modifier = Modifier.fillMaxWidth())
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row {
            OutlinedButton(onClick = onBack) { Text("Назад") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = { vm.create(comment, address) }, enabled = !state.sending && state.service != null) {
                Text(if (state.sending) "Отправка…" else "Создать заявку")
            }
        }
    }
}

@Composable
fun RequestsScreen(actions: AppActions, epoch: Int, onBack: () -> Unit) {
    val vm: RequestsViewModel = viewModel(key = "requests-$epoch", factory = screenFactory { RequestsViewModel(actions) })
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Мои заявки", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = { vm.refresh() }, enabled = !state.loading) { Text("Обновить") }
            TextButton(onClick = onBack) { Text("Назад") }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("Все") + RequestStatus.entries.map { it.title }).forEach { option ->
                FilterChip(selected = state.filter == option, onClick = { vm.filter(option) }, label = { Text(option) })
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (state.loading && state.visible.isEmpty()) CircularProgressIndicator()
        if (!state.loading && state.visible.isEmpty()) Text("Заявок пока нет")
        LazyColumn { items(state.visible, key = { it.localId }) { request -> RequestCard(request) } }
    }
}

@Composable
private fun RequestCard(request: ServiceRequest) {
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Заявка №${request.serverId ?: request.localId}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                StatusBadge(request.status.title)
            }
            if (request.syncState != SyncState.SYNCED) Text("Отправка не подтверждена", color = MaterialTheme.colorScheme.error)
            Text(request.comment)
            Text("Адрес: ${request.address}")
            Text(TimeFormat.relative(request.createdAt), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun NotificationsScreen(actions: AppActions, epoch: Int, onBack: () -> Unit) {
    val vm: NotificationsViewModel = viewModel(key = "notifications-$epoch", factory = screenFactory { NotificationsViewModel(actions) })
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Уведомления", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("Назад") }
        }
        if (state.notices.isEmpty()) Text("Уведомлений пока нет")
        LazyColumn { items(state.notices, key = { it.id }) { notice ->
            Card(onClick = { vm.markRead(notice.id) }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(notice.text, fontWeight = if (notice.isRead) FontWeight.Normal else FontWeight.SemiBold)
                    Text(TimeFormat.relative(notice.createdAt), style = MaterialTheme.typography.labelSmall)
                }
            }
        } }
    }
}
