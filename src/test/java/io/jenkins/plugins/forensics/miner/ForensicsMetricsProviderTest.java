package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.assertions.Assertions.*;
import static org.mockito.Mockito.*;

import edu.hm.hafner.coverage.FileNode;
import edu.hm.hafner.coverage.Metric;
import edu.hm.hafner.coverage.Value;
import edu.hm.hafner.util.FilteredLog;
import hudson.model.Run;
import io.jenkins.plugins.metrics.model.FolderValues;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link ForensicsMetricsProvider}.
 *
 * @author Ullrich Hafner
 */
class ForensicsMetricsProviderTest {
    @Test
    void shouldProvideCommitStatistics() {
        var provider = new ForensicsMetricsProvider();

        assertThat(provider.getId()).isEqualTo("forensics");
        assertThat(provider.getDisplayName()).isEqualTo(Messages.Metrics_DisplayName());
        assertThat(provider.getProvidedMetrics())
                .containsExactlyInAnyOrder(Metric.AUTHORS, Metric.COMMITS, Metric.CODE_CHURN);
    }

    @Test
    void shouldCreateEmptyTreeWithoutResults() {
        var tree = new ForensicsMetricsProvider().createTree(createRun(), createLog());

        assertThat(tree.getAllFileNodes()).isEmpty();
    }

    @Test
    void shouldCountDistinctAuthorsAndCommitsOfProjectAndFolders() {
        var first = new CommitDiffItem("1", "alice", 0);
        var second = new CommitDiffItem("2", "bob", 0);
        var third = new CommitDiffItem("3", "alice", 0);
        var a = createStatistics("src/A.java", 2, 2, 0, first, second);
        var b = createStatistics("src/B.java", 1, 1, 0, first);
        var c = createStatistics("C.java", 1, 1, 0, third);
        var unknown = createStatistics("Unknown.java", 1, 1, 0, new CommitDiffItem("4", "carol", 0));
        var run = createRun(createAction(a, b), createAction(c, unknown));
        var paths = Map.of(
                "src/A.java", "module/src/A.java",
                "src/B.java", "module/src/B.java",
                "C.java", "module/C.java");

        var values = new ForensicsMetricsProvider().createFolderValues(run, paths, createLog());

        assertThat(values.getValues(FolderValues.ROOT))
                .containsExactlyInAnyOrder(new Value(Metric.AUTHORS, 2), new Value(Metric.COMMITS, 3));
        assertThat(values.getValues("module"))
                .containsExactlyInAnyOrder(new Value(Metric.AUTHORS, 2), new Value(Metric.COMMITS, 3));
        assertThat(values.getValues("module/src"))
                .containsExactlyInAnyOrder(new Value(Metric.AUTHORS, 2), new Value(Metric.COMMITS, 2));
        assertThat(values.getValues("module/src/A.java")).isEmpty();
    }

    @Test
    void shouldCreateNoFolderValuesWithoutResults() {
        var values = new ForensicsMetricsProvider().createFolderValues(createRun(), Map.of(), createLog());

        assertThat(values.isEmpty()).isTrue();
    }

    @Test
    void shouldCreateFileForEachFileStatistics() {
        var run = createRun(
                createAction(createStatistics("src\\main\\java\\A.java", 2, 5, 100)),
                createAction(createStatistics("./B.java", 1, 1, 10)));

        var tree = new ForensicsMetricsProvider().createTree(run, createLog());

        assertThat(tree.getAllFileNodes())
                .extracting(FileNode::getRelativePath)
                .containsExactly("src/main/java/A.java", "B.java");
        assertThat(tree.getAllFileNodes()).first().satisfies(file -> {
            assertThat(file.getName()).isEqualTo("A.java");
            assertThat(file.getValue(Metric.AUTHORS)).contains(new Value(Metric.AUTHORS, 2));
            assertThat(file.getValue(Metric.COMMITS)).contains(new Value(Metric.COMMITS, 5));
            assertThat(file.getValue(Metric.CODE_CHURN)).contains(new Value(Metric.CODE_CHURN, 100));
        });
    }

    private FileStatistics createStatistics(
            final String fileName,
            final int authors,
            final int commits,
            final int churn,
            final CommitDiffItem... items) {
        var statistics = mock(FileStatistics.class);
        when(statistics.getCommits()).thenReturn(List.of(items));
        when(statistics.getFileName()).thenReturn(fileName);
        when(statistics.getNumberOfAuthors()).thenReturn(authors);
        when(statistics.getNumberOfCommits()).thenReturn(commits);
        when(statistics.getAbsoluteChurn()).thenReturn(churn);
        return statistics;
    }

    private ForensicsBuildAction createAction(final FileStatistics... files) {
        var statistics = mock(RepositoryStatistics.class);
        when(statistics.getFileStatistics()).thenReturn(List.of(files));
        var action = mock(ForensicsBuildAction.class);
        when(action.getResult()).thenReturn(statistics);
        return action;
    }

    private Run<?, ?> createRun(final ForensicsBuildAction... actions) {
        Run<?, ?> run = mock(Run.class);
        when(run.getActions(ForensicsBuildAction.class)).thenReturn(List.of(actions));
        return run;
    }

    private FilteredLog createLog() {
        return new FilteredLog("Errors");
    }
}
