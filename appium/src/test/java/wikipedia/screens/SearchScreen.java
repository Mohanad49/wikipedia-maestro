package wikipedia.screens;

import org.openqa.selenium.By;

import io.appium.java_client.android.AndroidDriver;

/**
 * Wikipedia's search, including the beta search experiment that installs are put in at random.
 *
 * <p>An install in the experiment behaves differently twice: a "BETA: A new way to search"
 * introduction opens instead of the search field, and the first tap on a suggestion opens a
 * results page instead of the article.
 */
public class SearchScreen extends Screen {

    private static final By SEARCH_CARD = label("Search Wikipedia");
    private static final By SEARCH_FIELD = id("search_src_text");
    private static final By BETA_INTRODUCTION = label("A new way to search");
    private static final By BETA_RESULTS = label("Sourced from human written Wikipedia articles");

    public SearchScreen(AndroidDriver driver) {
        super(driver);
    }

    public ArticleScreen openArticle(String title) {
        openSearchField();
        type(SEARCH_FIELD, title);
        // Fail here, not on a missing suggestion, if the text did not arrive.
        waitFor(idWithText("search_src_text", title));

        tap(plainText(title));
        if (waitForFirst(BETA_RESULTS, ArticleScreen.SAVE, CLOSE).equals(BETA_RESULTS)) {
            tap(plainText(title));
        }
        ArticleScreen article = new ArticleScreen(driver);
        article.waitUntilOpen();
        return article;
    }

    private void openSearchField() {
        tap(SEARCH_CARD);
        if (waitForFirst(SEARCH_FIELD, BETA_INTRODUCTION).equals(BETA_INTRODUCTION)) {
            // Back closes the introduction without opting into the beta. It is
            // shown once, so the second tap opens the normal search field.
            driver.navigate().back();
            tap(SEARCH_CARD);
        }
    }
}
