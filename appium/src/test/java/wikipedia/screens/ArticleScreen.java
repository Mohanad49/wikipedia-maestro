package wikipedia.screens;

import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

public class ArticleScreen extends Screen {

    static final By SAVE = id("page_save");

    /** The article is a web page inside the app, and "pcs" is the element that holds its content. */
    private static final By FIRST_TEXT = AppiumBy.androidClassChain(
            "**/*[`resource-id == 'pcs'`]/**/*[`text != nil AND text != ''`][1]");

    public ArticleScreen(AndroidDriver driver) {
        super(driver);
    }

    /** Save is on the article's own toolbar, so it shows that the article really opened. */
    void waitUntilOpen() {
        dismissUntilVisible(SAVE, CLOSE);
    }

    /** The title is the first text of the article, as long as the article has not been scrolled. */
    public String title() {
        return firstTextOnScreen();
    }

    /**
     * Swipes until the title has left the screen. The swipe starts above the bottom quarter of the
     * screen, where the app shows message bars: a swipe that starts on one does not move the page.
     */
    public void scrollDown() {
        String title = firstTextOnScreen();
        Dimension screen = driver.manage().window().getSize();
        Map<String, Object> swipe = Map.of(
                "left", screen.width / 4, "width", screen.width / 2,
                "top", screen.height / 10, "height", screen.height * 6 / 10,
                "direction", "down", "percent", 0.8);
        wait.until(d -> {
            driver.executeScript("mobile: scrollGesture", swipe);
            return !firstTextOnScreen().equals(title);
        });
    }

    private String firstTextOnScreen() {
        // An "Introducing Wikipedia games" dialog can open over the article and hide it.
        dismissUntilVisible(FIRST_TEXT, CLOSE);
        return textOf(FIRST_TEXT);
    }
}
