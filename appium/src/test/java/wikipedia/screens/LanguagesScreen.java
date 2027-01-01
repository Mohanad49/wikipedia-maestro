package wikipedia.screens;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;

/** The "Wikipedia languages" list in settings, and the picker that adds to it. */
public class LanguagesScreen extends Screen {

    private static final By LISTED_LANGUAGE = id("wiki_language_title");
    private static final By PICKER_SEARCH_BUTTON = AppiumBy.accessibilityId("Search");
    private static final By PICKER_SEARCH_FIELD = AppiumBy.className("android.widget.EditText");

    public LanguagesScreen(AndroidDriver driver) {
        super(driver);
    }

    /** Adds a language by its English name. */
    public void add(String englishName) {
        tap(label("Add language"));
        tap(PICKER_SEARCH_BUTTON);
        type(PICKER_SEARCH_FIELD, englishName);
        tap(plainText(englishName));
    }

    /**
     * Whether the list shows a language under its own name. The picker shows the same names, so
     * this looks for the list's own id: without it, the check would pass with nothing added.
     */
    public boolean lists(String nativeName) {
        try {
            waitFor(idWithText("wiki_language_title", nativeName));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public List<String> listed() {
        return driver.findElements(LISTED_LANGUAGE).stream().map(WebElement::getText).toList();
    }
}
