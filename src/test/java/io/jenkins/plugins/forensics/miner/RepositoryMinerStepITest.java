package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.assertions.Assertions.*;

import edu.hm.hafner.util.FilteredLog;
import hudson.EnvVars;
import hudson.FilePath;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.scm.SCM;
import io.jenkins.plugins.forensics.miner.FileStatistics.FileStatisticsBuilder;
import io.jenkins.plugins.util.IntegrationTestWithJenkinsPerSuite;
import java.io.IOException;
import java.io.Serial;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.TestExtension;

/**
 * Integration tests for the class {@link RepositoryMinerStep}.
 *
 * @author Ullrich Hafner
 */
class RepositoryMinerStepITest extends IntegrationTestWithJenkinsPerSuite {
    private static final String FIRST = "first";
    private static final String SECOND = "second";

    @Test
    void shouldStoreResultsOfSeveralStepsInDifferentFiles() throws IOException, InterruptedException {
        var project = createFreeStyleProject();
        Run<?, ?> build = buildSuccessfully(project);

        mine(build, FIRST);
        mine(build, SECOND);
        build.save();

        assertThat(build.getActions(ForensicsBuildAction.class))
                .extracting(ForensicsBuildAction::getUrlName)
                .containsExactly("forensics", "forensics-1");

        project.doReload(); // the results are read from the files

        var actions = project.getBuildByNumber(build.getNumber()).getActions(ForensicsBuildAction.class);
        assertThat(actions).hasSize(2);
        assertThat(actions.get(0).getResult()).hasOnlyFiles(FIRST);
        assertThat(actions.get(1).getResult()).hasOnlyFiles(SECOND);
    }

    private void mine(final Run<?, ?> build, final String name) throws IOException, InterruptedException {
        var workspace = new FilePath(build.getRootDir()).child(name);

        new RepositoryMinerStep()
                .perform(
                        build,
                        workspace,
                        new EnvVars(),
                        workspace.createLauncher(TaskListener.NULL),
                        TaskListener.NULL);
    }

    /** Factory for a miner that reports a single file with the name of the workspace. */
    @TestExtension
    @SuppressWarnings({"unused", "PMD.PublicMemberInNonPublicType"})
    public static class WorkspaceMinerFactory extends MinerFactory {
        @Override
        public Optional<RepositoryMiner> createMiner(
                final SCM scm,
                final Run<?, ?> run,
                final FilePath workspace,
                final TaskListener listener,
                final FilteredLog logger) {
            return Optional.of(new SingleFileMiner(workspace.getName()));
        }
    }

    /** A miner that reports a single file. */
    private static class SingleFileMiner extends RepositoryMiner {
        @Serial
        private static final long serialVersionUID = 1L;

        private final String fileName;

        SingleFileMiner(final String fileName) {
            super();

            this.fileName = fileName;
        }

        @Override
        public RepositoryStatistics mine(final RepositoryStatistics previousStatistics, final FilteredLog logger) {
            var statistics = new RepositoryStatistics();
            statistics.add(new FileStatisticsBuilder().build(fileName));
            return statistics;
        }
    }
}
