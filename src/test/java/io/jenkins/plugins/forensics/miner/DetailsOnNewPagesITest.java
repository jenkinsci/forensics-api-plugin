package io.jenkins.plugins.forensics.miner;

import static org.assertj.core.api.Assertions.assertThat;

import edu.hm.hafner.util.TreeStringBuilder;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.Run;
import io.jenkins.plugins.forensics.reference.ReferenceBuild;
import io.jenkins.plugins.util.IntegrationTestWithJenkinsPerSuite;
import java.io.IOException;
import java.util.List;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

/**
 * Verifies that the new build page shows the SCM statistics and the reference build as details instead of summaries,
 * and that the new job page has no trend charts of these statistics if the new build page is on.
 */
class DetailsOnNewPagesITest extends IntegrationTestWithJenkinsPerSuite {
    private static final String NEW_JOB_PAGE_FLAG = "new-job-page.flag.defaultValue";
    private static final String NEW_BUILD_PAGE_FLAG = "new-build-page.flag.defaultValue";
    private static final String SCM_KEY = "git https://example.com/repo.git";
    private static final String SUMMARIES = "#reference-build, [id^=commits-statistics-of-], [id^=scm-forensics-of-]";

    @AfterEach
    void clearFlags() {
        System.clearProperty(NEW_JOB_PAGE_FLAG);
        System.clearProperty(NEW_BUILD_PAGE_FLAG);
    }

    @Test
    void shouldShowDetailsInsteadOfSummariesOnNewBuildPage() throws IOException, SAXException {
        var project = createProjectWithTwoBuilds();
        Run<?, ?> reference = project.getBuildByNumber(1);
        Run<?, ?> build = project.getBuildByNumber(2);
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        var page = getPage(build.getUrl());

        assertThat(page.querySelectorAll(SUMMARIES)).isEmpty();
        assertThat(findDetail(page, "Reference build: " + reference.getFullDisplayName()))
                .satisfies(detail -> assertThat(href(detail)).endsWith("/" + reference.getUrl()));
        assertThat(findDetail(page, "SCM Forensics of 1 file"))
                .satisfies(detail -> assertThat(href(detail)).endsWith("/" + build.getUrl() + "forensics"));
        assertThat(findDetail(page, "2 new commits (+5 −1 lines)").getNodeName())
                .isEqualTo("button");
    }

    @Test
    void shouldLinkToMessagesIfThereIsNoReferenceBuild() throws IOException, SAXException {
        var project = createFreeStyleProject();
        Run<?, ?> build = buildSuccessfully(project);
        build.addAction(new ReferenceBuild(build, List.of("No reference job"), Result.SUCCESS));
        build.save();
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        var page = getPage(build.getUrl());

        assertThat(page.querySelectorAll(SUMMARIES)).isEmpty();
        assertThat(href(findDetail(page, "No reference build found"))).endsWith("/" + build.getUrl() + "reference");
    }

    @Test
    void shouldShowSummariesOnClassicBuildPage() throws IOException, SAXException {
        var project = createProjectWithTwoBuilds();

        var page = getPage(project.getBuildByNumber(2).getUrl());

        assertThat(page.querySelectorAll(SUMMARIES)).hasSize(3);
        assertThat(page.querySelectorAll(".jenkins-details__item")).isEmpty();
    }

    @Test
    void shouldNotShowTrendsOnNewJobPageWithNewBuildPage() throws IOException, SAXException {
        var project = createProjectWithTwoBuilds();
        System.setProperty(NEW_JOB_PAGE_FLAG, "true");
        System.setProperty(NEW_BUILD_PAGE_FLAG, "true");

        var page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend")).isEmpty();
        assertThat(page.querySelectorAll(".test-trend-caption")).isEmpty();
    }

    @Test
    void shouldShowTrendsOnNewJobPageWithClassicBuildPage() throws IOException, SAXException {
        var project = createProjectWithTwoBuilds();
        System.setProperty(NEW_JOB_PAGE_FLAG, "true");

        var page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend")).hasSize(2);
    }

    @Test
    void shouldShowTrendsOnClassicJobPage() throws IOException, SAXException {
        var project = createProjectWithTwoBuilds();

        var page = getPage(project.getUrl());

        assertThat(page.querySelectorAll(".echarts-trend")).hasSize(2);
    }

    private FreeStyleProject createProjectWithTwoBuilds() throws IOException {
        var project = createFreeStyleProject();
        Run<?, ?> first = buildSuccessfully(project);
        addStatistics(first);
        Run<?, ?> second = buildSuccessfully(project);
        addStatistics(second);
        second.addAction(new ReferenceBuild(second, List.of("Found reference build"), Result.SUCCESS, first));
        second.save();
        return project;
    }

    private void addStatistics(final Run<?, ?> build) throws IOException {
        var file = new TreeStringBuilder().intern("src/main/java/Main.java");
        var commits = List.of(
                new CommitDiffItem("1", "one", 10).addLines(3).deleteLines(1).setNewPath(file),
                new CommitDiffItem("2", "two", 20).addLines(2).setNewPath(file));
        var statistics = new RepositoryStatistics("2");
        statistics.addAll(commits);
        build.addAction(new ForensicsBuildAction(build, statistics, 1, SCM_KEY, 0));
        build.addAction(new CommitStatisticsBuildAction(build, SCM_KEY, new CommitStatistics(commits)));
        build.save();
    }

    private HtmlPage getPage(final String url) throws IOException, SAXException {
        try (var webClient = getJenkins().createWebClient().withJavaScriptEnabled(false)) {
            return webClient.goTo(url);
        }
    }

    private DomNode findDetail(final HtmlPage page, final String text) {
        var details = page.querySelectorAll(".jenkins-details__item").stream()
                .filter(detail -> detail.getTextContent().strip().equals(text))
                .toList();
        assertThat(details).as("Details with text '%s'", text).hasSize(1);
        return details.get(0);
    }

    private String href(final DomNode detail) {
        assertThat(detail.getNodeName()).isEqualTo("a");
        return detail.getAttributes().getNamedItem("href").getNodeValue();
    }
}
