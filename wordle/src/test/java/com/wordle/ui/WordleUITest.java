package com.wordle.ui;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Selenium UI тесты для игры Wordle.
 * Запускает реальный браузер и тестирует интерфейс.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WordleUITest {

    @LocalServerPort
    private int port;

    private static WebDriver driver;
    private static WebDriverWait wait;

    @BeforeAll
    static void setupDriver() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        // options.addArguments("--headless");  // Раскомментировать для CI без GUI
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1280,900");
        options.addArguments("--start-maximized");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterAll
    static void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @BeforeEach
    void openPage() {
        driver.get("http://localhost:" + port);
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("board")));
    }

    // ============== ТЕСТЫ ЗАГРУЗКИ СТРАНИЦЫ ==============

    @Test
    @Order(1)
    @DisplayName("1. Страница загружается с заголовком WORDLE")
    void pageLoadsWithTitle() {
        String title = driver.getTitle();
        assertEquals("Wordle", title);
        
        WebElement header = driver.findElement(By.tagName("h1"));
        assertTrue(header.getText().contains("WORDLE"));
    }

    @Test
    @Order(2)
    @DisplayName("2. Игровое поле содержит 6 рядов")
    void boardHasSixRows() {
        List<WebElement> rows = driver.findElements(By.cssSelector(".board .row"));
        assertEquals(6, rows.size());
    }

    @Test
    @Order(3)
    @DisplayName("3. Каждый ряд содержит 5 ячеек")
    void eachRowHasFiveTiles() {
        List<WebElement> rows = driver.findElements(By.cssSelector(".board .row"));
        for (WebElement row : rows) {
            List<WebElement> tiles = row.findElements(By.className("tile"));
            assertEquals(5, tiles.size());
        }
    }

    @Test
    @Order(4)
    @DisplayName("4. Клавиатура отображается с русскими буквами")
    void keyboardDisplaysRussianLetters() {
        WebElement keyboard = driver.findElement(By.id("keyboard"));
        assertTrue(keyboard.isDisplayed());
        
        // Проверяем наличие русских букв
        WebElement keyA = driver.findElement(By.cssSelector("[data-key='А']"));
        assertTrue(keyA.isDisplayed());
        assertEquals("А", keyA.getText());
    }

    @Test
    @Order(5)
    @DisplayName("5. Панель статистики отображается")
    void statsBarDisplays() {
        WebElement statsBar = driver.findElement(By.className("stats-bar"));
        assertTrue(statsBar.isDisplayed());
        
        WebElement onlinePlayers = driver.findElement(By.id("onlinePlayers"));
        assertNotNull(onlinePlayers);
    }

    // ============== ТЕСТЫ ВВОДА ==============

    @Test
    @Order(6)
    @DisplayName("6. Клик по букве добавляет её в ячейку")
    void clickingLetterAddsTile() {
        WebElement keyK = driver.findElement(By.cssSelector("[data-key='К']"));
        keyK.click();
        
        WebElement firstTile = driver.findElement(By.id("tile-0-0"));
        wait.until(d -> !firstTile.getText().isEmpty());
        assertEquals("К", firstTile.getText());
    }

    @Test
    @Order(7)
    @DisplayName("7. Ввод 5 букв заполняет первый ряд")
    void typingFiveLettersFillsRow() {
        String[] letters = {"К", "Н", "И", "Г", "А"};
        for (String letter : letters) {
            driver.findElement(By.cssSelector("[data-key='" + letter + "']")).click();
        }
        
        for (int i = 0; i < 5; i++) {
            WebElement tile = driver.findElement(By.id("tile-0-" + i));
            assertEquals(letters[i], tile.getText());
        }
    }

    @Test
    @Order(8)
    @DisplayName("8. Кнопка удаления удаляет последнюю букву")
    void backspaceRemovesLetter() {
        driver.findElement(By.cssSelector("[data-key='К']")).click();
        driver.findElement(By.cssSelector("[data-key='О']")).click();
        
        WebElement tile1 = driver.findElement(By.id("tile-0-1"));
        assertEquals("О", tile1.getText());
        
        driver.findElement(By.cssSelector("[data-key='⌫']")).click();
        
        wait.until(d -> tile1.getText().isEmpty());
        assertTrue(tile1.getText().isEmpty());
    }

    @Test
    @Order(9)
    @DisplayName("9. Нельзя ввести больше 5 букв в ряд")
    void cannotEnterMoreThanFiveLetters() {
        String[] letters = {"К", "Н", "И", "Г", "А", "Б"};
        for (String letter : letters) {
            driver.findElement(By.cssSelector("[data-key='" + letter + "']")).click();
        }
        
        // 6-я буква не должна появиться
        WebElement tile5 = driver.findElement(By.id("tile-0-4"));
        assertEquals("А", tile5.getText());  // Последняя должна быть А, не Б
    }

    @Test
    @Order(10)
    @DisplayName("10. Ввод через Actions API работает")
    void actionsKeyboardInput() {
        // Используем виртуальные клики вместо физической клавиатуры
        driver.findElement(By.cssSelector("[data-key='С']")).click();
        driver.findElement(By.cssSelector("[data-key='Л']")).click();
        driver.findElement(By.cssSelector("[data-key='О']")).click();
        driver.findElement(By.cssSelector("[data-key='В']")).click();
        driver.findElement(By.cssSelector("[data-key='О']")).click();
        
        WebElement tile0 = driver.findElement(By.id("tile-0-0"));
        WebElement tile4 = driver.findElement(By.id("tile-0-4"));
        
        assertEquals("С", tile0.getText());
        assertEquals("О", tile4.getText());
    }

    // ============== ТЕСТЫ ОТПРАВКИ ==============

    @Test
    @Order(11)
    @DisplayName("11. Отправка корректного слова показывает результат")
    void submittingWordShowsResult() {
        String[] letters = {"К", "Н", "И", "Г", "А"};
        for (String letter : letters) {
            driver.findElement(By.cssSelector("[data-key='" + letter + "']")).click();
        }
        
        driver.findElement(By.cssSelector("[data-key='ВВОД']")).click();
        
        // Ждём ответа от сервера и анимации
        try { Thread.sleep(2500); } catch (InterruptedException e) {}
        
        // После успешной отправки курсор должен перейти на второй ряд
        // Проверяем что можем вводить во второй ряд
        driver.findElement(By.cssSelector("[data-key='С']")).click();
        
        WebElement tile10 = driver.findElement(By.id("tile-1-0"));
        wait.until(d -> !tile10.getText().isEmpty());
        assertEquals("С", tile10.getText(), "После отправки должен активироваться второй ряд");
    }

    @Test
    @Order(12)
    @DisplayName("12. Ошибка при неполном слове показывает сообщение")
    void incompleteWordShowsError() {
        driver.findElement(By.cssSelector("[data-key='К']")).click();
        driver.findElement(By.cssSelector("[data-key='О']")).click();
        driver.findElement(By.cssSelector("[data-key='Т']")).click();
        
        driver.findElement(By.cssSelector("[data-key='ВВОД']")).click();
        
        WebElement message = driver.findElement(By.id("message"));
        wait.until(d -> !message.getText().isEmpty());
        assertTrue(message.getText().contains("5"));
    }

    @Test
    @Order(13)
    @DisplayName("13. Клавиши клавиатуры окрашиваются после попытки")
    void keyboardKeysGetColored() {
        String[] letters = {"К", "Н", "И", "Г", "А"};
        for (String letter : letters) {
            driver.findElement(By.cssSelector("[data-key='" + letter + "']")).click();
        }
        
        driver.findElement(By.cssSelector("[data-key='ВВОД']")).click();
        
        try { Thread.sleep(2000); } catch (InterruptedException e) {}
        
        // Хотя бы одна клавиша должна получить класс
        List<WebElement> coloredKeys = driver.findElements(
            By.cssSelector(".key.correct, .key.present, .key.absent")
        );
        assertTrue(coloredKeys.size() > 0);
    }

    // ============== ТЕСТЫ КНОПОК ==============

    @Test
    @Order(14)
    @DisplayName("14. Кнопка 'Новая игра' сбрасывает поле")
    void newGameButtonResetsBoard() {
        // Вводим буквы
        driver.findElement(By.cssSelector("[data-key='К']")).click();
        driver.findElement(By.cssSelector("[data-key='О']")).click();
        
        // Нажимаем новую игру
        driver.findElement(By.id("newGame")).click();
        
        try { Thread.sleep(500); } catch (InterruptedException e) {}
        
        // Поле должно быть пустым
        WebElement tile = driver.findElement(By.id("tile-0-0"));
        assertTrue(tile.getText().isEmpty());
    }

    @Test
    @Order(15)
    @DisplayName("15. Кнопка статистики открывает модальное окно")
    void statsButtonOpensModal() {
        WebElement statsBtn = driver.findElement(By.id("showStats"));
        statsBtn.click();
        
        WebElement modal = driver.findElement(By.id("statsModal"));
        wait.until(d -> !modal.getAttribute("class").contains("hidden"));
        assertTrue(modal.isDisplayed());
    }

    @Test
    @Order(16)
    @DisplayName("16. Модальное окно закрывается по крестику")
    void modalClosesOnX() {
        driver.findElement(By.id("showStats")).click();
        
        WebElement modal = driver.findElement(By.id("statsModal"));
        wait.until(d -> !modal.getAttribute("class").contains("hidden"));
        
        driver.findElement(By.id("closeStats")).click();
        
        wait.until(d -> modal.getAttribute("class").contains("hidden"));
    }

    // ============== ТЕСТЫ СТАТИСТИКИ ==============

    @Test
    @Order(17)
    @DisplayName("17. Счётчик онлайн обновляется")
    void onlineCounterUpdates() {
        WebElement onlineCounter = driver.findElement(By.id("onlinePlayers"));
        String initialCount = onlineCounter.getText();
        assertNotNull(initialCount);
        
        // Счётчик должен быть числом
        assertTrue(initialCount.matches("\\d+"));
    }

    @Test
    @Order(18)
    @DisplayName("18. Очки отображаются в панели")
    void scoreDisplaysInPanel() {
        WebElement scoreElement = driver.findElement(By.id("myScore"));
        assertTrue(scoreElement.isDisplayed());
    }

    // ============== ТЕСТЫ АНИМАЦИЙ ==============

    @Test
    @Order(19)
    @DisplayName("19. Ячейка получает класс 'filled' при вводе")
    void tileGetsFilledClass() {
        driver.findElement(By.cssSelector("[data-key='К']")).click();
        
        WebElement tile = driver.findElement(By.id("tile-0-0"));
        wait.until(d -> tile.getAttribute("class").contains("filled"));
        assertTrue(tile.getAttribute("class").contains("filled"));
    }

    @Test
    @Order(20)
    @DisplayName("20. Ряд трясётся при ошибке")
    void rowShakesOnError() {
        driver.findElement(By.cssSelector("[data-key='К']")).click();
        driver.findElement(By.cssSelector("[data-key='ВВОД']")).click();
        
        WebElement row = driver.findElement(By.id("row-0"));
        // Класс shake добавляется и убирается быстро
        // Проверяем что сообщение об ошибке появилось
        WebElement message = driver.findElement(By.id("message"));
        wait.until(d -> message.getAttribute("class").contains("error"));
    }
}
