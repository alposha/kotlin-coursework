package com.example.coursework.ui.screen

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.coursework.ui.theme.CourseworkTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Нетривиальный UI-тест для MapScreen.
 *
 * Тестирует основные UI элементы и их взаимодействие:
 * - Начальное состояние экрана
 * - Отображение карты
 * - Zoom контролы (+/-)
 * - Отсутствие элементов управления маршрутом в начале
 *
 * Это упрощенный UI-тест, который проверяет корректность рендеринга
 * основных компонентов без необходимости моков сетевых запросов.
 */
@RunWith(AndroidJUnit4::class)
class MapScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * ТЕСТ 1: Проверка начального состояния экрана
     *
     * Что проверяем:
     * - Карта отображается
     * - Кнопки управления маршрутом НЕ видны (START и END не установлены)
     * - Zoom контролы видны и доступны
     */
    @Test
    fun начальное_состояние_экрана_отображается_корректно() {
        // Запускаем экран
        composeTestRule.setContent {
            CourseworkTheme {
                MapScreen()
            }
        }

        // Ждём отрисовки UI
        composeTestRule.waitForIdle()

        // ========== ПРОВЕРКА КАРТЫ ==========
        // Карта должна быть видна
        composeTestRule
            .onNodeWithTag("map")
            .assertExists("Карта должна быть отображена")
            .assertIsDisplayed()

        // ========== ПРОВЕРКА ZOOM КОНТРОЛОВ ==========
        // Кнопка Zoom In (+) должна быть видна
        composeTestRule
            .onNodeWithText("+")
            .assertExists("Кнопка Zoom In должна существовать")
            .assertIsDisplayed()
            .assertIsEnabled()

        // Кнопка Zoom Out (-) должна быть видна
        composeTestRule
            .onNodeWithText("-")
            .assertExists("Кнопка Zoom Out должна существовать")
            .assertIsDisplayed()
            .assertIsEnabled()

        // ========== ПРОВЕРКА ОТСУТСТВИЯ КНОПОК МАРШРУТА ==========
        // В начальном состоянии кнопка Build Route не должна быть видна
        composeTestRule
            .onNodeWithText("Build Route")
            .assertDoesNotExist()

        // Кнопка Clear также не должна быть видна
        composeTestRule
            .onNodeWithText("Clear")
            .assertDoesNotExist()

        // Кнопка Rebuild не должна быть видна
        composeTestRule
            .onNodeWithText("Rebuild")
            .assertDoesNotExist()

        // ========== ПРОВЕРКА ОТСУТСТВИЯ ИНФОРМАЦИИ О МАРШРУТЕ ==========
        // Не должно быть карточки с информацией о времени
        composeTestRule
            .onAllNodesWithText("Время:", substring = true)
            .assertCountEquals(0)

        // Не должно быть информации о расстоянии
        composeTestRule
            .onAllNodesWithText("Расстояние:", substring = true)
            .assertCountEquals(0)

        // Не должно быть списка POI
        composeTestRule
            .onAllNodesWithText("Найдено объектов:", substring = true)
            .assertCountEquals(0)
    }

    /**
     * ТЕСТ 2: Проверка работы Zoom контролов
     *
     * Что проверяем:
     * - Кнопки Zoom In и Zoom Out кликабельны
     * - После клика карта остаётся видимой
     * - Не возникает ошибок при зумировании
     */
    @Test
    fun zoom_контролы_работают_корректно() {
        composeTestRule.setContent {
            CourseworkTheme {
                MapScreen()
            }
        }

        composeTestRule.waitForIdle()

        // ========== ТЕСТ ZOOM IN ==========
        // Кликаем на кнопку Zoom In
        composeTestRule
            .onNodeWithText("+")
            .assertIsDisplayed()
            .performClick()

        // Ждём обработки клика
        composeTestRule.waitForIdle()

        // Карта должна остаться видимой после зума
        composeTestRule
            .onNodeWithTag("map")
            .assertIsDisplayed()

        // ========== ТЕСТ ZOOM OUT ==========
        // Кликаем на кнопку Zoom Out
        composeTestRule
            .onNodeWithText("-")
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitForIdle()

        // Карта должна остаться видимой
        composeTestRule
            .onNodeWithTag("map")
            .assertIsDisplayed()

        // ========== МНОЖЕСТВЕННЫЕ КЛИКИ ==========
        // Проверяем, что можно кликать несколько раз подряд
        repeat(3) {
            composeTestRule.onNodeWithText("+").performClick()
            composeTestRule.waitForIdle()
        }

        repeat(3) {
            composeTestRule.onNodeWithText("-").performClick()
            composeTestRule.waitForIdle()
        }

        // Карта всё ещё видна после множественных операций
        composeTestRule
            .onNodeWithTag("map")
            .assertIsDisplayed()
    }

    /**
     * ТЕСТ 3: Проверка отсутствия Loading индикатора в начале
     *
     * Что проверяем:
     * - В начальном состоянии нет индикатора загрузки
     * - Loading появляется только при построении маршрута
     */
    @Test
    fun loading_индикатор_не_отображается_в_начальном_состоянии() {
        composeTestRule.setContent {
            CourseworkTheme {
                MapScreen()
            }
        }

        composeTestRule.waitForIdle()

        // Loading индикатор не должен быть виден
        composeTestRule
            .onNodeWithTag("loading")
            .assertDoesNotExist()

        // Также проверяем по ContentDescription
        composeTestRule
            .onAllNodesWithContentDescription("Loading")
            .assertCountEquals(0)
    }

    /**
     * ТЕСТ 4: Проверка структуры экрана
     *
     * Что проверяем:
     * - Все основные компоненты присутствуют в UI дереве
     * - Карта находится в правильном контейнере
     * - Zoom контролы доступны
     */
    @Test
    fun структура_экрана_корректна() {
        composeTestRule.setContent {
            CourseworkTheme {
                MapScreen()
            }
        }

        composeTestRule.waitForIdle()

        // ========== ПРОВЕРКА НАЛИЧИЯ ОСНОВНЫХ ЭЛЕМЕНТОВ ==========
        // Карта
        composeTestRule.onNodeWithTag("map").assertExists()

        // Zoom контролы
        composeTestRule.onNodeWithText("+").assertExists()
        composeTestRule.onNodeWithText("-").assertExists()

        // Проверяем, что есть ровно 2 кнопки с текстом + и -
        composeTestRule.onAllNodesWithText("+").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("-").assertCountEquals(1)
    }

    /**
     * ТЕСТ 5: Проверка отзывчивости UI
     *
     * Что проверяем:
     * - UI не зависает при множественных кликах
     * - Элементы остаются доступными после взаимодействия
     */
    @Test
    fun ui_остаётся_отзывчивым_при_множественных_действиях() {
        composeTestRule.setContent {
            CourseworkTheme {
                MapScreen()
            }
        }

        composeTestRule.waitForIdle()

        // Выполняем серию действий
        repeat(5) { iteration ->
            // Zoom in
            composeTestRule.onNodeWithText("+").performClick()
            composeTestRule.waitForIdle()

            // Проверяем, что карта всё ещё видна
            composeTestRule.onNodeWithTag("map").assertIsDisplayed()

            // Zoom out
            composeTestRule.onNodeWithText("-").performClick()
            composeTestRule.waitForIdle()

            // Карта остаётся видимой
            composeTestRule.onNodeWithTag("map").assertIsDisplayed()
        }

        // После всех операций UI элементы всё ещё доступны
        composeTestRule.onNodeWithText("+").assertIsEnabled()
        composeTestRule.onNodeWithText("-").assertIsEnabled()
        composeTestRule.onNodeWithTag("map").assertIsDisplayed()
    }
}
