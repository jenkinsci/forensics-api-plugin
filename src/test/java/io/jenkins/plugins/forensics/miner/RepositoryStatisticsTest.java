package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.assertions.Assertions.*;

import edu.hm.hafner.util.TreeString;
import edu.hm.hafner.util.TreeStringBuilder;
import io.jenkins.plugins.forensics.miner.FileStatistics.FileStatisticsBuilder;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junitpioneer.jupiter.Issue;

/**
 * Tests the class {@link RepositoryStatistics}.
 *
 * @author Ullrich Hafner
 */
class RepositoryStatisticsTest {
    private static final String NOTHING = "nothing";
    private static final String FILE = "file";
    private static final TreeString FILE_TREE_STRING = new TreeStringBuilder().intern(FILE);
    private static final int ONE_DAY = 60 * 60 * 24;

    @Test
    void shouldCreateEmptyInstance() {
        var empty = new RepositoryStatistics();

        assertThat(empty.size()).isEqualTo(0);
        assertThat(empty)
                .isEmpty()
                .hasNoFiles()
                .hasNoFileStatistics()
                .hasLatestCommitId(StringUtils.EMPTY)
                .hasTotalLinesOfCode(0)
                .hasTotalChurn(0);

        assertThatExceptionOfType(NoSuchElementException.class).isThrownBy(() -> empty.get(NOTHING));
    }

    @Test
    void shouldAddStatisticsFor1File() {
        var repositoryStatistics = new RepositoryStatistics();
        repositoryStatistics.add(createFileStatistics());
        verifyTotalsStatistics(repositoryStatistics, createFileStatistics());
    }

    @Test
    void shouldAddAllStatisticsFor1File() {
        var repositoryStatistics = new RepositoryStatistics();
        repositoryStatistics.addAll(Set.of(createFileStatistics()));
        verifyTotalsStatistics(repositoryStatistics, createFileStatistics());
    }

    private void verifyTotalsStatistics(final RepositoryStatistics statistics, final FileStatistics fileStatistics) {
        assertThat(statistics)
                .isNotEmpty()
                .hasFiles(FILE)
                .hasFileStatistics(fileStatistics)
                .hasTotalLinesOfCode(1)
                .hasTotalChurn(3);
        assertThat(statistics.get(FILE)).isEqualTo(fileStatistics);
    }

    private FileStatistics createFileStatistics() {
        var fileStatistics = new FileStatisticsBuilder().build(FILE);
        var commit = new CommitDiffItem("1", "one", ONE_DAY * 9)
                .addLines(2)
                .deleteLines(1)
                .setNewPath(FILE_TREE_STRING);
        fileStatistics.inspectCommit(commit);
        return fileStatistics;
    }

    @Test
    void shouldAddStatisticsFor1Commit() {
        var statistics = new RepositoryStatistics();
        statistics.addAll(Collections.singletonList(createCommit()));
        assertThat(statistics)
                .isNotEmpty()
                .hasFiles(FILE)
                .hasTotalLinesOfCode(1)
                .hasTotalChurn(5);
    }

    private CommitDiffItem createCommit() {
        return new CommitDiffItem("SHA", "author", 1).deleteLines(2).addLines(3).setNewPath(FILE_TREE_STRING);
    }

    @Test
    @Issue("https://github.com/jenkinsci/git-forensics-plugin/issues/1385")
    void shouldCreateIndependentCopy() {
        var original = createStatisticsOfTwoFiles();

        var copy = original.copy();
        assertThat(copy)
                .isEqualTo(original)
                .hasLatestCommitId("SHA")
                .hasTotalLinesOfCode(150)
                .hasTotalChurn(150)
                .hasLatestStatistics(original.getLatestStatistics());

        copy.addAll(List.of(createCommit("2", "A.java", 10), createMove("3", "B.java", "C.java", 1)));

        assertThat(copy).hasOnlyFiles("A.java", "C.java").hasTotalLinesOfCode(161);
        assertThat(original)
                .isEqualTo(createStatisticsOfTwoFiles())
                .hasOnlyFiles("A.java", "B.java")
                .hasTotalLinesOfCode(150);
        assertThat(original.get("B.java")).hasFileName("B.java").hasNumberOfCommits(1);
    }

    @ParameterizedTest(name = "{0} is renamed to {1}")
    @CsvSource({"Old.java, New.java", "New.java, Old.java"})
    @Issue("https://github.com/jenkinsci/git-forensics-plugin/issues/1385")
    void shouldCopyFilesIfOldNameOfRenamedFileIsReused(final String oldName, final String newName) {
        var original = new RepositoryStatistics();
        original.addAll(List.of(
                createCommit("1", oldName, 100), createMove("2", oldName, newName, 1), createCommit("3", oldName, 7)));

        var copy = original.copy();

        assertThat(copy).isEqualTo(original).hasOnlyFiles(oldName, newName);
        assertThat(copy.get(oldName)).hasNumberOfCommits(1).hasLinesOfCode(7);
        assertThat(copy.get(newName)).hasNumberOfCommits(2).hasLinesOfCode(101);
    }

    private RepositoryStatistics createStatisticsOfTwoFiles() {
        var statistics = new RepositoryStatistics("SHA");
        statistics.addAll(List.of(createCommit("1", "A.java", 100), createCommit("1", "B.java", 50)));
        return statistics;
    }

    private CommitDiffItem createMove(
            final String id, final String oldName, final String newName, final int addedLines) {
        return createCommit(id, newName, addedLines).setOldPath(TreeString.valueOf(oldName));
    }

    private CommitDiffItem createCommit(final String id, final String fileName, final int addedLines) {
        return new CommitDiffItem(id, "author", 1).addLines(addedLines).setNewPath(TreeString.valueOf(fileName));
    }
}
