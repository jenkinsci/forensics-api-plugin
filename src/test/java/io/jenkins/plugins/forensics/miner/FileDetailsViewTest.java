package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.assertions.Assertions.*;

import io.jenkins.plugins.forensics.miner.FileDetailsView.ForensicsRow;
import io.jenkins.plugins.forensics.util.CommitDecorator.NullDecorator;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link FileDetailsView}.
 *
 * @author Ullrich Hafner
 */
class FileDetailsViewTest {
    @Test
    void shouldEscapeAuthor() {
        var commit = new CommitDiffItem("1", "<b>author</b>", 1).addLines(2).deleteLines(3);

        var row = new ForensicsRow(commit, new NullDecorator());

        assertThat(row.getAuthor()).isEqualTo("&lt;b&gt;author&lt;/b&gt;");
        assertThat(row.getAddedLines()).isEqualTo(2);
        assertThat(row.getDeletedLines()).isEqualTo(3);
    }
}
