package ru.course.cityservices.network

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

// 1. Тесты делят один экземпляр FakeApi и зависят от общего счётчика вызовов:
//    «пятая заявка падает» проходит только если перед ним выполнено ровно
//    четыре createRequest. Запуск этого теста одного - падение.
// 2. Порядок выполнения тестов в JUnit не гарантирован: любой другой тест,
//    тронувший счетчик, ломает ожидания.
// 3. runBlocking с реальными задержками: набор выполняется несколько секунд.
class FakeApiTest {

    @Test
    fun `четыре заявки подряд создаются успешно`() = runBlocking {
        val api = FakeApi(pause = {}, random = { 1f })
        repeat(times = 4) { i ->
            val created = api.createRequest(
                userId = 1L,
                serviceId = 1L,
                comment = "Заявка номер ${i + 1}",
                address = "ул. Ленина, 12",
                clientId = "first-$i",
            )
            assertEquals("Создана", created.status)
        }
    }

    @Test
    fun `повторный clientId не создает дубль`() = runBlocking {
        val api = FakeApi(pause = {}, random = { 1f })
        val first = api.createRequest(1L, 1L, "Заявка", "ул. Ленина, 12", "stable-id")
        val second = api.createRequest(1L, 1L, "Заявка", "ул. Ленина, 12", "stable-id")
        assertEquals(first.id, second.id)
        assertEquals(1, api.getRequests(1L).count { it.clientId == "stable-id" })
    }

    @Test
    fun `потерянный ответ можно повторить без дубля`() = runBlocking {
        val api = FakeApi(pause = {}, random = { 1f })
        repeat(4) { i -> api.createRequest(1L, 1L, "Заявка $i", "ул. Ленина, 12", "id-$i") }
        try {
            api.createRequest(1L, 1L, "Пятая заявка", "ул. Ленина, 12", "retry-id")
            throw AssertionError("Ожидалась потеря ответа")
        } catch (_: IOException) { }
        val repeated = api.createRequest(1L, 1L, "Пятая заявка", "ул. Ленина, 12", "retry-id")
        assertEquals(1, api.getRequests(1L).count { it.id == repeated.id })
    }

    @Test
    fun `каталог содержит восемь услуг`() = runBlocking {
        assertEquals(8, FakeApi(pause = {}).getServices().size)
    }

}
