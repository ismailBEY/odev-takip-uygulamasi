package tr.edu.odevakisi.task;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskFlowE2EIT {
    @Value("${local.server.port}") private int port;
    private WebDriver browser;

    @BeforeEach
    void openBrowser() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage", "--window-size=1280,900");
        browser = new ChromeDriver(options);
    }

    @AfterEach
    void closeBrowser() {
        if (browser != null) browser.quit();
    }

    @Test
    void studentCanAddAndCompleteHomework() {
        WebDriverWait wait = new WebDriverWait(browser, Duration.ofSeconds(15));
        browser.get("http://localhost:" + port + "/");
        browser.findElement(By.id("task-title")).sendKeys("Selenium ile kontrol");
        browser.findElement(By.cssSelector("#task-form button[type='submit']")).click();

        var task = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//li[.//span[normalize-space()='Selenium ile kontrol']]")));
        task.findElement(By.className("complete")).click();
        wait.until(ExpectedConditions.attributeContains(task, "class", "done"));
        assertTrue(task.getText().contains("Selenium ile kontrol"));
    }
}
