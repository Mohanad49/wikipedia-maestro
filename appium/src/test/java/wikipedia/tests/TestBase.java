package wikipedia.tests;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.openqa.selenium.OutputType;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.service.local.AppiumDriverLocalService;
import io.appium.java_client.service.local.AppiumServiceBuilder;

/** Starts one Appium server for the run, and a fresh session with cleared app data for each test. */
public abstract class TestBase {

    private static AppiumDriverLocalService server;

    protected AndroidDriver driver;

    @BeforeSuite
    public static void startServer() {
        server = new AppiumServiceBuilder()
                .withIPAddress("127.0.0.1")
                // The default is 20 seconds, and a busy machine can need longer
                // to load the driver the first time.
                .withTimeout(Duration.ofSeconds(60))
                .withLogFile(new File("target/appium.log"))
                .build();
        // The log file is enough. Without this it is printed to the console as well.
        server.clearOutPutStreams();
        server.start();
    }

    @BeforeMethod
    public void startApp() {
        // With a package and no APK path, Appium clears the installed app's data
        // and launches it, which is what `clearState: true` does in Maestro.
        UiAutomator2Options options = new UiAutomator2Options()
                .setAppPackage("org.wikipedia")
                // The first launch goes straight to onboarding, not to the main activity.
                .setAppWaitActivity("org.wikipedia.*")
                // Maestro grants the app every permission by default, so this does too.
                .autoGrantPermissions();
        // The URL, not the server object: given the object, the client stops the
        // server on quit(), and the next test's server overwrites the log.
        driver = new AndroidDriver(server.getUrl(), options);
    }

    @AfterMethod(alwaysRun = true)
    public void stopApp(ITestResult result) throws IOException {
        if (driver == null) {
            return;
        }
        try {
            if (!result.isSuccess()) {
                saveEvidence(result.getName());
            }
        } finally {
            driver.quit();
        }
    }

    @AfterSuite(alwaysRun = true)
    public static void stopServer() {
        server.stop();
    }

    private void saveEvidence(String testName) throws IOException {
        Path folder = Files.createDirectories(Path.of("target", "failures"));
        Files.write(folder.resolve(testName + ".png"), driver.getScreenshotAs(OutputType.BYTES));
        Files.writeString(folder.resolve(testName + ".xml"), driver.getPageSource());
    }
}
