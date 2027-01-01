package wikipedia.tests;

import static org.assertj.core.api.Assertions.assertThat;

import org.testng.annotations.Test;

import wikipedia.screens.HomeScreen;
import wikipedia.screens.LanguagesScreen;

/** The Appium version of .maestro/tests/language_switch.yaml. */
public class LanguageSwitchTest extends TestBase {

    @Test
    public void languageSwitch() {
        LanguagesScreen languages = new HomeScreen(driver)
                .skipOnboarding()
                .openLanguageSettings();

        languages.add("Arabic");

        assertThat(languages.lists("العربية"))
                .withFailMessage(() -> "العربية is not in the list: " + languages.listed())
                .isTrue();
    }
}
