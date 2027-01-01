package wikipedia.tests;

import static org.assertj.core.api.Assertions.assertThat;

import org.testng.annotations.Test;

import wikipedia.screens.ArticleScreen;
import wikipedia.screens.HomeScreen;

/** The Appium version of .maestro/tests/search_article.yaml. */
public class SearchArticleTest extends TestBase {

    @Test
    public void searchArticle() {
        ArticleScreen article = new HomeScreen(driver)
                .skipOnboarding()
                .openSearch()
                .openArticle("Albert Einstein");

        assertThat(article.title()).isEqualTo("Albert Einstein");

        article.scrollDown();
    }
}
