package task_23;

import com.microsoft.playwright.*;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class StatusCodeApiUiTest {
    private Playwright playwright;
    private APIRequestContext apiRequest;
    private Browser browser;
    private Page page;

    @BeforeEach
    void setup() {
        playwright = Playwright.create();

        // Настройка API контекста
        apiRequest = playwright.request().newContext(
                new APIRequest.NewContextOptions()
                        .setBaseURL("https://the-internet.herokuapp.com")
        );

        // Настройка браузера
        browser = playwright.chromium().launch(
                new BrowserType.LaunchOptions()
                        .setHeadless(true)
                        .setSlowMo(500)
        );

        page = browser.newPage();
        // Установка таймаута ожидания элементов на странице
        page.setDefaultTimeout(15000);

        // Навигация на страницу статус кодов один раз
        page.navigate("https://the-internet.herokuapp.com/status_codes");
        page.waitForSelector("div.example");
    }

    @Test
    void testStatusCodesCombined() {
        // Проверка кодов 200 и 404 через API и UI с возвратом на страницу статус кодов
        for (int code : new int[]{200, 404}) {
            int apiStatus = getApiStatusCode(code);
            int uiStatus = getUiStatusCode(code);

            assertEquals(code, apiStatus);
            assertEquals(code, uiStatus);
            assertEquals(apiStatus, uiStatus);

            page.navigate("https://the-internet.herokuapp.com/status_codes");
            page.waitForSelector("div.example");
        }
    }

    private int getApiStatusCode(int code) {
        // Проверка доступности эндпоинта /status_codes/{code} через API
        APIResponse response = apiRequest.get("/status_codes/" + code);
        return response.status();
    }

    private int getUiStatusCode(int code) {
        try {
            Locator link = page.locator("text=" + code).first();

            // Переход на страницу /status_codes и клик по ссылке с кодом
            Response response = page.waitForResponse(
                    res -> res.url().endsWith("/status_codes/" + code),
                    () -> link.click(new Locator.ClickOptions().setTimeout(15000))
            );
            return response.status();
        } catch (Exception e) {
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
