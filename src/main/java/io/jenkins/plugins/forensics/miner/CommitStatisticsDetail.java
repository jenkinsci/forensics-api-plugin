package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.util.VisibleForTesting;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.List;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;

/**
 * Shows the commit statistics of a repository in the details of the build page. The detail opens a dialog with the
 * statistics.
 */
public class CommitStatisticsDetail extends Detail {
    private final CommitStatisticsBuildAction action;

    /**
     * Creates a new instance of {@link CommitStatisticsDetail}.
     *
     * @param run
     *         the build that shows the detail
     * @param action
     *         the commit statistics of a repository
     */
    @VisibleForTesting
    CommitStatisticsDetail(final Run<?, ?> run, final CommitStatisticsBuildAction action) {
        super(run);

        this.action = action;
    }

    public CommitStatisticsBuildAction getAction() {
        return action;
    }

    @Override
    public String getIconClassName() {
        return "symbol-git-compare-outline plugin-ionicons-api";
    }

    @Override
    public String getDisplayName() {
        var statistics = action.getCommitStatistics();
        return Messages.Detail_CommitStatistics(
                statistics.getCommitCount(), statistics.getAddedLines(), statistics.getDeletedLines());
    }

    /**
     * Creates the details for the commit statistics of a build.
     */
    @Extension
    @SuppressWarnings("rawtypes")
    public static class CommitStatisticsDetailFactory extends DetailFactory<Run> {
        @Override
        public Class<Run> type() {
            return Run.class;
        }

        @NonNull
        @Override
        public List<? extends Detail> createFor(@NonNull final Run target) {
            Run<?, ?> run = target;
            return run.getActions(CommitStatisticsBuildAction.class).stream()
                    .map(action -> new CommitStatisticsDetail(run, action))
                    .toList();
        }
    }
}
