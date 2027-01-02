package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.Build;
import edu.hm.hafner.echarts.BuildResult;
import edu.umd.cs.findbugs.annotations.CheckForNull;
import hudson.model.Run;
import java.util.Iterator;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The history of the commit statistics of a repository, starting with the specified build. Builds without statistics
 * are skipped. Older builds are loaded on demand only.
 *
 * @author Ullrich Hafner
 */
class CommitStatisticsHistory implements Iterable<BuildResult<CommitStatisticsBuildAction>> {
    @CheckForNull
    private final Run<?, ?> latestBuild;

    private final String scmKey;

    /**
     * Creates a new history.
     *
     * @param latestBuild
     *         the build to start with, the history is empty if there is no such build
     * @param scmKey
     *         key of the repository
     */
    CommitStatisticsHistory(@CheckForNull final Run<?, ?> latestBuild, final String scmKey) {
        this.latestBuild = latestBuild;
        this.scmKey = scmKey;
    }

    @Override
    public Iterator<BuildResult<CommitStatisticsBuildAction>> iterator() {
        return Stream.<Run<?, ?>>iterate(latestBuild, Objects::nonNull, Run::getPreviousBuild)
                .flatMap(run -> findResult(run).stream())
                .iterator();
    }

    /**
     * Returns whether there are at least two results, so that a trend can be shown.
     *
     * @return {@code true} if there are at least two results, {@code false} otherwise
     */
    boolean hasMultipleResults() {
        var results = iterator();
        if (results.hasNext()) {
            results.next();
        }
        return results.hasNext();
    }

    private Optional<BuildResult<CommitStatisticsBuildAction>> findResult(final Run<?, ?> run) {
        return run.getActions(CommitStatisticsBuildAction.class).stream()
                .filter(action -> scmKey.equals(action.getScmKey()))
                .findFirst()
                .map(action -> new BuildResult<>(createBuild(run), action));
    }

    private Build createBuild(final Run<?, ?> run) {
        return new Build(run.getNumber(), run.getDisplayName(), (int) (run.getTimeInMillis() / 1000));
    }
}
