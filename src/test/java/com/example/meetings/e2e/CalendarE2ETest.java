package com.example.meetings.e2e;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tarefa 5 — End-to-End tests com Selenium.
 * Liga-se à app já em execução em localhost:8080.
 * Antes de correr: mvn spring-boot:run noutra janela do terminal.
 */
@TestMethodOrder(org.junit.jupiter.api.MethodOrderer.OrderAnnotation.class)
class CalendarE2ETest {

    private static WebDriver driver;
    private static WebDriverWait wait;
    private static final String BASE = "http://localhost:8080";
    private static final String RUN_ID = String.valueOf(System.currentTimeMillis()).substring(7);

    @BeforeAll
    static void setUpDriver() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions opts = new ChromeOptions();
        opts.addArguments("--headless", "--no-sandbox", "--disable-dev-shm-usage");
        driver = new ChromeDriver(opts);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterAll
    static void tearDown() {
        if (driver != null) driver.quit();
    }

    @BeforeEach
    void clearSession() {
    }

    /**
     * Regista um utilizador e verifica que o registo foi bem sucedido.
     * Lança AssertionError se ficar na página de registo (username já existe).
     */
    private void register(String username, String email, String password) {
        driver.get(BASE + "/register");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
        driver.findElement(By.id("username")).sendKeys(username);
        driver.findElement(By.id("email")).sendKeys(email);
        driver.findElement(By.id("password")).sendKeys(password);
        driver.findElement(By.cssSelector(".card button[type=submit]")).click();
        wait.until(ExpectedConditions.not(
                ExpectedConditions.urlToBe(BASE + "/register")));
    }

    private void login(String username, String password) {
        driver.get(BASE + "/login");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
        driver.findElement(By.id("username")).sendKeys(username);
        driver.findElement(By.id("password")).sendKeys(password);
        driver.findElement(By.cssSelector(".card button[type=submit]")).click();
        wait.until(ExpectedConditions.urlContains("/calendar"));
    }

    /**
     * Tarefa 5 — E2E: registo redirige para login com mensagem de sucesso.
     */
    @Test
    @Order(1)
    void register_redirectsToLogin() {
        String user = "e2euser1" + RUN_ID;
        register(user, user + "@test.com", "pass123");
        assertTrue(driver.getCurrentUrl().contains("/login"),
                "Deve redirigir para /login mas está em: " + driver.getCurrentUrl());
        assertTrue(driver.getCurrentUrl().contains("registered"),
                "URL deve conter 'registered' mas é: " + driver.getCurrentUrl());
    }

    /**
     * Tarefa 5 — E2E: login com credenciais válidas abre o calendário.
     */
    @Test
    @Order(2)
    void login_validCredentials_opensCalendar() {
        String user = "e2euser2" + RUN_ID;
        register(user, user + "@test.com", "pass123");
        login(user, "pass123");
        assertEquals(BASE + "/calendar", driver.getCurrentUrl(),
                "Deve estar no calendário após login");
    }

    /**
     * Tarefa 5 — E2E: propor reunião aparece no calendário.
     */
    @Test
    @Order(3)
    void proposeMeeting_appearsInCalendar() {
        String user = "e2euser3" + RUN_ID;
        register(user, user + "@test.com", "pass123");
        login(user, "pass123");

        driver.get(BASE + "/meetings/new");
        wait.until(ExpectedConditions.presenceOfElementLocated(By.id("title")));

        driver.findElement(By.id("title")).sendKeys("E2E Test Meeting");

        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("document.getElementById('start').value = '2026-06-01T10:00'");
        js.executeScript("document.getElementById('end').value   = '2026-06-01T11:00'");

        driver.findElement(By.cssSelector(".card form button[type=submit]")).click();

        wait.until(ExpectedConditions.urlContains("/calendar"));

        String body = driver.findElement(By.tagName("body")).getText();
        assertTrue(body.contains("E2E Test Meeting"),
                "Calendário deve conter 'E2E Test Meeting'");
    }

    /**
     * Tarefa 5 — E2E: página /discover carrega sem erros.
     * O título real da página é "Discover events".
     */
    @Test
    @Order(4)
    void discoverPage_loadsSuccessfully() {
        String user = "e2euser4" + RUN_ID;
        register(user, user + "@test.com", "pass123");
        login(user, "pass123");

        driver.get(BASE + "/discover");
        wait.until(ExpectedConditions.titleContains("Discover events"));
        assertTrue(driver.getTitle().contains("Discover events"),
                "Título deve ser 'Discover events' mas é: " + driver.getTitle());
    }
}