package wikipedia.screens;

import org.openqa.selenium.By;

import io.appium.java_client.android.AndroidDriver;

public class HomeScreen extends Screen {

    private static final By SEARCH_TAB = id("nav_tab_search");
    private static final By MORE_TAB = id("nav_tab_more");

    public HomeScreen(AndroidDriver driver) {
        super(driver);
    }

    /** Onboarding screens differ between builds, so this taps through whichever ones appear. */
    public HomeScreen skipOnboarding() {
        dismissUntilVisible(MORE_TAB, label("Forward"), label("Skip"), CLOSE);
        return this;
    }

    public SearchScreen openSearch() {
        tap(SEARCH_TAB);
        return new SearchScreen(driver);
    }

    public LanguagesScreen openLanguageSettings() {
        tap(MORE_TAB);
        tap(label("Settings"));
        tap(label("Wikipedia languages"));
        return new LanguagesScreen(driver);
    }
}
