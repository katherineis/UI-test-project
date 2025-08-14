package tests;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

public class UITest {

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeEach
    void setUp() {
        WebDriverManager.chromedriver().setup();

        // Настройка ChromeOptions для избежания обнаружения автоматизации
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.setExperimentalOption("excludeSwitches", Collections.singletonList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);
        options.addArguments("--start-maximized");
        options.addArguments("--disable-extensions");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--disable-notifications");

        // Можно добавить пользовательский профиль (если есть)
        // options.addArguments("user-data-dir=C:/path/to/your/profile");

        driver = new ChromeDriver(options);

        // Увеличиваем время ожидания до 15 секунд
        wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void searchInGoogle() {
        try {
            driver.get("https://www.google.com");

            // Проверяем на наличие CAPTCHA
            checkForCaptcha();

            // Если появилось окно cookies — соглашаемся
            try {
                WebElement agreeButton = wait.until(ExpectedConditions.elementToBeClickable(
                        By.xpath("//div[contains(@class,'VfPpkd')]//button | //button[.='Принять все'] | //button[.='Accept all']")));
                agreeButton.click();
            } catch (Exception ignored) {
                // Попапа может не быть
            }

            // Проверяем на наличие CAPTCHA после закрытия cookies
            checkForCaptcha();

            // Находим поле поиска и вводим запрос
            WebElement searchBox = wait.until(ExpectedConditions.elementToBeClickable(By.name("q")));
            searchBox.sendKeys("Selenium WebDriver");

            // Добавляем небольшую паузу перед отправкой
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            searchBox.sendKeys(Keys.ENTER);

            // Проверяем на наличие CAPTCHA после поиска
            checkForCaptcha();

            // Ждём появления первого результата поиска
            WebElement firstResult = wait.until(ExpectedConditions.presenceOfElementLocated(
                    By.cssSelector("h3"))); // h3 обычно есть у заголовков ссылок

            // Дополнительная проверка заголовка страницы
            assertTrue(driver.getTitle().contains("Selenium WebDriver"),
                    "Заголовок страницы не содержит 'Selenium WebDriver'");

            assertTrue(firstResult.getText().toLowerCase().contains("selenium") ||
                            driver.getPageSource().toLowerCase().contains("selenium"),
                    "Результаты поиска не содержат 'Selenium'");

        } catch (CaptchaException e) {
            fail("Обнаружена CAPTCHA: " + e.getMessage());
        } catch (Exception e) {
            // Делаем скриншот при ошибке
            takeScreenshot("search_test_error");
            throw e;
        }
    }

    private void checkForCaptcha() {
        if (driver.getPageSource().contains("unusual traffic") ||
                driver.getPageSource().contains("детектирована необычная активность") ||
                driver.getPageSource().contains("CAPTCHA")) {
            throw new CaptchaException("Обнаружена CAPTCHA на странице");
        }
    }

    private void takeScreenshot(String fileName) {
        try {
            TakesScreenshot ts = (TakesScreenshot) driver;
            byte[] screenshot = ts.getScreenshotAs(OutputType.BYTES);
            // Здесь можно сохранить скриншот в файл
            // Files.write(Paths.get(fileName + ".png"), screenshot);
        } catch (Exception e) {
            System.err.println("Не удалось сделать скриншот: " + e.getMessage());
        }
    }

    private static class CaptchaException extends RuntimeException {
        public CaptchaException(String message) {
            super(message);
        }
    }
}