package task_24;

import com.microsoft.playwright.*;
import org.aeonbits.owner.ConfigFactory;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import task_24.config.EnvConfig;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StatusCodeCombinedTest {
    private Playwright playwright;
    private APIRequestContext apiRequest;
    private Browser browser;
    private Page page;
    private static EnvConfig config;

    @BeforeAll
    static void loadConfig() {
        System.setProperty("env", System.getProperty("env", "dev"));
        config = ConfigFactory.create(EnvConfig.class, System.getProperties());
    }

    @BeforeEach
    void setup() {
        playwright = Playwright.create();

        // API контекст с базовым URL из конфига
        apiRequest = playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL(config.baseUrl())
        );

        // Настройка браузера
        browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(true)
                        .setSlowMo(100)
        );

        page = browser.newPage();
        page.setDefaultTimeout(40000);
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 404})
    void testStatusCodeCombined(int statusCode) {
        // API проверка
        // Проверка доступности эндпоинта /status_codes/{statusCode} через API
        int apiStatus = getApiStatusCode(statusCode);

        // UI проверка
        // Переход на страницу /status_codes и клик по ссылке с кодом
        int uiStatus = getUiStatusCode(statusCode);

        // Сравнение результатов
        // Сравнение статус-кодов, полученных через API и UI
        assertEquals(apiStatus, uiStatus,
                "API и UI вернули разные статус коды для " + statusCode);
    }

    private int getApiStatusCode(int code) {
        APIResponse response = apiRequest.get("/status_codes/" + code);
        assertEquals(code, response.status(),
                "API: Неверный статус код для " + code);
        return response.status();
    }

    private int getUiStatusCode(int code) {
        try {
            // Навигация на страницу статус кодов
            page.navigate(config.baseUrl() + "/status_codes");
            page.waitForSelector("div.example");

            // Локатор
            Locator link = page.locator(
                    String.format("a[href*='status_codes/%d']", code)
            ).first();

            // Перехват ответа перед кликом
            Response response = page.waitForResponse(
                    res -> res.url().endsWith("/status_codes/" + code),
                    () -> link.click(new Locator.ClickOptions().setTimeout(10000))
            );

            return response.status();

        } catch (Exception e) {
            // Скриншот с именем, включающим код ошибки
            // Снятие скриншота с именем файла, включающим код ошибки
            page.screenshot(new Page.ScreenshotOptions()
                    .setPath(Paths.get("screenshots/status-code-" + code + "-error.png")));
            throw new RuntimeException("UI проверка упала для кода " + code, e);
        }
    }

    @AfterEach
    void teardown() {
        // Закрытие страницы, браузера, API-контекста и Playwright
        page.close();
        browser.close();
        apiRequest.dispose();
        playwright.close();
    }
}
