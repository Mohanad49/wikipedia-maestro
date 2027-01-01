package wikipedia.screens;

import java.time.Duration;
import java.util.Arrays;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

/** What every screen shares: the driver, one explicit wait, and the few ways the tests touch the app. */
abstract class Screen {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    /** On the announcements that the app opens over a screen at its own timing. */
    protected static final By CLOSE = label("Close");

    protected final AndroidDriver driver;
    protected final WebDriverWait wait;

    protected Screen(AndroidDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, TIMEOUT);
        // The app redraws while it loads, so an element can go stale between
        // finding it and using it. Look it up again instead of failing.
        this.wait.ignoring(StaleElementReferenceException.class);
    }

    protected static By id(String name) {
        return AppiumBy.id("org.wikipedia:id/" + name);
    }

    protected static By idWithText(String name, String text) {
        return AppiumBy.androidPredicateString(
                "resource-id == 'org.wikipedia:id/" + name + "' AND text == '" + text + "'");
    }

    /** Matches visible text or a content description, as Maestro's `text:` selector does. */
    protected static By label(String label) {
        return AppiumBy.androidPredicateString(
                "text == '" + label + "' OR content-desc == '" + label + "'");
    }

    /** Matches plain text only, so not a text field the test has just typed the same words into. */
    protected static By plainText(String text) {
        return AppiumBy.androidPredicateString(
                "class == 'android.widget.TextView' AND text == '" + text + "'");
    }

    protected void waitFor(By locator) {
        wait.until(d -> d.findElement(locator));
    }

    protected void tap(By locator) {
        wait.until(d -> {
            d.findElement(locator).click();
            return true;
        });
    }

    protected void type(By field, String text) {
        wait.until(d -> {
            d.findElement(field).sendKeys(text);
            return true;
        });
    }

    protected String textOf(By locator) {
        return wait.until(d -> d.findElement(locator).getText());
    }

    protected boolean isVisible(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    /** Waits until one of the locators is on screen and returns that one. */
    protected By waitForFirst(By... locators) {
        return wait.until(d -> Arrays.stream(locators).filter(this::isVisible).findFirst().orElse(null));
    }

    /** Taps whatever is in the way, in any order and number, until the target is on screen. */
    protected void dismissUntilVisible(By target, By... inTheWay) {
        wait.until(d -> {
            for (By control : inTheWay) {
                d.findElements(control).stream().findFirst().ifPresent(WebElement::click);
            }
            return isVisible(target);
        });
    }
}
