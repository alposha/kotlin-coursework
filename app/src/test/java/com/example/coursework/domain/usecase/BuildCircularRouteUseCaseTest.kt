package com.example.coursework.domain.usecase

import com.example.coursework.data.graphhopper.GraphHopperClient
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Route
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.*
import kotlin.math.*

/**
 * Нетривиальный unit-тест для алгоритма построения кругового маршрута.
 *
 * Тестирует:
 * - Корректность математических расчетов координат промежуточных точек
 * - Итеративный алгоритм уменьшения радиуса
 * - Граничные случаи (первая попытка успешна, достигнут maxIterations)
 * - Взаимодействие с GraphHopper API
 */
class BuildCircularRouteUseCaseTest {

    private lateinit var mockGraphHopperClient: GraphHopperClient
    private lateinit var useCase: BuildCircularRouteUseCase

    // Константы для тестов
    private val moscowCenter = Point(lat = 55.7558, lon = 37.6173) // Красная площадь
    private val earthRadiusMeters = 6371000.0

    @Before
    fun setup() {
        // Создаем mock GraphHopper клиента
        mockGraphHopperClient = mock()
        useCase = BuildCircularRouteUseCase(mockGraphHopperClient)
    }

    /**
     * ТЕСТ 1: Проверка расчета промежуточных точек P1 и P2
     *
     * Что проверяем:
     * - Точка P1 находится на правильном расстоянии от старта
     * - Точка P2 находится на правильном расстоянии от старта
     * - Используется формула смещения координат на сфере
     */
    @Test
    fun `расчет промежуточных точек P1 и P2 на правильном расстоянии`() = runTest {
        // Arrange: настраиваем тестовые данные
        val maxTimeMinutes = 60
        val expectedRadius = (maxTimeMinutes / 60.0) * 4.0 * 1000.0 / 3.0 // ~1333 метра

        // Mock: GraphHopper вернет маршрут, который подходит с первой попытки
        val mockRoute = Route(
            points = listOf(moscowCenter, moscowCenter, moscowCenter, moscowCenter),
            distance = 4000.0,
            time = 3000.0 // 50 минут - меньше чем maxTime
        )

        // Перехватываем вызов GraphHopper, чтобы проверить переданные точки
        var capturedPoints: List<Point>? = null
        whenever(mockGraphHopperClient.getRoute(any())).thenAnswer { invocation ->
            capturedPoints = invocation.getArgument(0)
            mockRoute
        }

        // Act: вызываем use case
        useCase.invoke(moscowCenter, maxTimeMinutes)

        // Assert: проверяем, что были переданы 4 точки (start, P1, P2, start)
        assertNotNull("GraphHopper должен быть вызван", capturedPoints)
        assertEquals("Должно быть 4 точки: start -> P1 -> P2 -> start", 4, capturedPoints?.size)

        val points = capturedPoints!!
        val start = points[0]
        val p1 = points[1]
        val p2 = points[2]
        val end = points[3]

        // Проверяем, что первая и последняя точки совпадают (круговой маршрут)
        assertEquals("Начало и конец должны совпадать", start.lat, end.lat, 0.0001)
        assertEquals("Начало и конец должны совпадать", start.lon, end.lon, 0.0001)

        // Проверяем расстояние от start до P1 (должно быть примерно равно radius)
        val distanceToP1 = haversineDistance(start, p1)
        assertEquals(
            "P1 должна быть на расстоянии $expectedRadius метров",
            expectedRadius,
            distanceToP1,
            100.0 // допуск 100 метров (погрешность упрощенных формул)
        )

        // Проверяем расстояние от start до P2
        val distanceToP2 = haversineDistance(start, p2)
        assertEquals(
            "P2 должна быть на расстоянии $expectedRadius метров",
            expectedRadius,
            distanceToP2,
            100.0
        )
    }

    /**
     * ТЕСТ 2: Проверка угла между точками P1 и P2
     *
     * Что проверяем:
     * - P2 смещена от P1 на 120° (треугольная конфигурация)
     * - Это обеспечивает равномерное распределение точек
     */
    @Test
    fun `угол между P1 и P2 относительно старта составляет 120 градусов`() = runTest {
        // Arrange
        val mockRoute = Route(
            points = listOf(moscowCenter, moscowCenter, moscowCenter, moscowCenter),
            distance = 4000.0,
            time = 3000.0
        )

        var capturedPoints: List<Point>? = null
        whenever(mockGraphHopperClient.getRoute(any())).thenAnswer { invocation ->
            capturedPoints = invocation.getArgument(0)
            mockRoute
        }

        // Act
        useCase.invoke(moscowCenter, 60)

        // Assert: вычисляем углы от старта до P1 и P2
        val points = capturedPoints!!
        val start = points[0]
        val p1 = points[1]
        val p2 = points[2]

        val angleToP1 = bearing(start, p1)
        val angleToP2 = bearing(start, p2)

        // Разница углов должна быть 120° (или 240° в другую сторону)
        var angleDifference = abs(angleToP2 - angleToP1)
        if (angleDifference > 180) {
            angleDifference = 360 - angleDifference
        }

        assertEquals(
            "Угол между P1 и P2 должен быть 120°",
            120.0,
            angleDifference,
            5.0 // допуск 5° из-за округлений
        )
    }

    /**
     * ТЕСТ 3: Итеративное уменьшение радиуса
     *
     * Что проверяем:
     * - При превышении времени радиус уменьшается на 10%
     * - Алгоритм делает несколько попыток до достижения цели
     * - GraphHopper вызывается несколько раз с разными радиусами
     */
    @Test
    fun `итеративное уменьшение радиуса при превышении времени`() = runTest {
        // Arrange: Mock возвращает маршруты с разным временем
        val maxTimeMinutes = 60
        val maxTimeSeconds = maxTimeMinutes * 60.0

        // Первые 2 попытки: маршрут слишком длинный
        // 3-я попытка: маршрут подходит
        val callResults = mutableListOf(
            Route(points = listOf(moscowCenter), distance = 5000.0, time = 4200.0), // 70 мин
            Route(points = listOf(moscowCenter), distance = 4500.0, time = 3900.0), // 65 мин
            Route(points = listOf(moscowCenter), distance = 4000.0, time = 3500.0)  // 58 мин
        )

        var callIndex = 0
        whenever(mockGraphHopperClient.getRoute(any())).thenAnswer {
            callResults[callIndex++]
        }

        // Act
        val result = useCase.invoke(moscowCenter, maxTimeMinutes)

        // Assert: проверяем, что было сделано 3 вызова
        verify(mockGraphHopperClient, times(3)).getRoute(any())

        // Проверяем, что вернулся маршрут из 3-й попытки
        assertEquals("Должен вернуться успешный маршрут", 3500.0, result.time ?: 0.0, 0.01)
    }

    /**
     * ТЕСТ 4: Первая попытка успешна - итераций не требуется
     *
     * Что проверяем:
     * - Если первый маршрут подходит, алгоритм не делает лишних попыток
     * - GraphHopper вызывается только 1 раз
     */
    @Test
    fun `первая попытка успешна - итераций не требуется`() = runTest {
        // Arrange: маршрут подходит с первой попытки
        val mockRoute = Route(
            points = listOf(moscowCenter),
            distance = 3000.0,
            time = 2700.0 // 45 минут < 60 минут
        )

        whenever(mockGraphHopperClient.getRoute(any())).thenReturn(mockRoute)

        // Act
        val result = useCase.invoke(moscowCenter, 60)

        // Assert: только 1 вызов
        verify(mockGraphHopperClient, times(1)).getRoute(any())
        assertEquals("Должен вернуться маршрут из первой попытки", 2700.0, result.time ?: 0.0, 0.01)
    }

    /**
     * ТЕСТ 5: Достигнут maxIterations - возвращается последний маршрут
     *
     * Что проверяем:
     * - Алгоритм не зацикливается
     * - После 10 попыток возвращается fallback результат
     * - Итого 11 вызовов: 10 итераций + 1 fallback
     */
    @Test
    fun `достигнут maxIterations - возвращается последний маршрут`() = runTest {
        // Arrange: все маршруты слишком длинные
        val longRoute = Route(
            points = listOf(moscowCenter),
            distance = 6000.0,
            time = 4500.0 // 75 минут - всегда превышает лимит
        )

        whenever(mockGraphHopperClient.getRoute(any())).thenReturn(longRoute)

        // Act
        val result = useCase.invoke(moscowCenter, 60)

        // Assert: было 11 вызовов (10 итераций + 1 fallback)
        verify(mockGraphHopperClient, times(11)).getRoute(any())

        // Вернулся последний маршрут (даже если он превышает лимит)
        assertEquals("Должен вернуться последний маршрут", 4500.0, result.time ?: 0.0, 0.01)
    }

    /**
     * ТЕСТ 6: Расчет начального радиуса по времени и скорости
     *
     * Что проверяем:
     * - Формула: distance = (maxTime / 60) * walkingSpeed * 1000
     * - Начальный радиус = distance / 3
     */
    @Test
    fun `расчет начального радиуса соответствует формуле`() = runTest {
        // Arrange
        val maxTimeMinutes = 90
        val walkingSpeedKmh = 4.0

        // Ожидаемые значения по формуле
        val expectedDistance = (maxTimeMinutes / 60.0) * walkingSpeedKmh * 1000.0 // 6000 м
        val expectedRadius = expectedDistance / 3.0 // 2000 м

        val mockRoute = Route(
            points = listOf(moscowCenter, moscowCenter, moscowCenter, moscowCenter),
            distance = 5000.0,
            time = 5000.0
        )

        var capturedPoints: List<Point>? = null
        whenever(mockGraphHopperClient.getRoute(any())).thenAnswer { invocation ->
            capturedPoints = invocation.getArgument(0)
            mockRoute
        }

        // Act
        useCase.invoke(moscowCenter, maxTimeMinutes)

        // Assert: проверяем расстояние от start до P1 в первом вызове
        val points = capturedPoints!!
        val start = points[0]
        val p1 = points[1]
        val actualRadius = haversineDistance(start, p1)

        assertEquals(
            "Начальный радиус должен быть $expectedRadius метров",
            expectedRadius,
            actualRadius,
            150.0 // допуск из-за округлений и погрешности формул
        )
    }

    // ========== ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ ==========

    /**
     * Формула Haversine для расчета расстояния между двумя точками на сфере
     *
     * Используется для проверки корректности расчета координат
     */
    private fun haversineDistance(a: Point, b: Point): Double {
        val R = earthRadiusMeters

        val lat1 = a.lat * PI / 180
        val lat2 = b.lat * PI / 180
        val dLat = (b.lat - a.lat) * PI / 180
        val dLon = (b.lon - a.lon) * PI / 180

        val aVal = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) *
                sin(dLon / 2) * sin(dLon / 2)

        val c = 2 * atan2(sqrt(aVal), sqrt(1 - aVal))

        return R * c
    }

    /**
     * Вычисляет азимут (bearing) от точки A до точки B
     *
     * Результат в градусах (0° = север, 90° = восток)
     */
    private fun bearing(from: Point, to: Point): Double {
        val lat1 = from.lat * PI / 180
        val lat2 = to.lat * PI / 180
        val dLon = (to.lon - from.lon) * PI / 180

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)

        val bearing = atan2(y, x) * 180 / PI
        return (bearing + 360) % 360 // нормализуем в диапазон 0-360°
    }
}
