package io.jenkins.plugins.forensics.miner;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AddedVersusDeletedLinesForensicsSeriesBuilderTest {
    private static final String ADDED = "added";
    private static final String DELETED = "deleted";

    @Test
    void shouldCreateSeriesWithMockito() {
        var actionStub = mock(ForensicsBuildAction.class);
        when(actionStub.getCommitStatistics()).thenReturn(createCommitStatistics(1, 2));

        assertThat(new AddedVersusDeletedLinesForensicsSeriesBuilder().computeSeries(actionStub))
                .containsEntry(ADDED, 1.0)
                .containsEntry(DELETED, 2.0);
    }

    private CommitStatistics createCommitStatistics(final int added, final int deleted) {
        List<CommitDiffItem> commits = new ArrayList<>();

        var item = new CommitDiffItem("1", "author", 1);
        item.addLines(added).deleteLines(deleted);

        commits.add(item);

        return new CommitStatistics(commits);
    }
}
