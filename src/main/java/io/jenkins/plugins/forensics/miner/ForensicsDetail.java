package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.util.VisibleForTesting;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.List;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;
import org.kohsuke.stapler.Stapler;

/**
 * Shows the SCM forensics of a repository in the details of the build page. The detail links to the page with the
 * statistics of the files.
 */
public class ForensicsDetail extends Detail {
    private final ForensicsBuildAction action;

    /**
     * Creates a new instance of {@link ForensicsDetail}.
     *
     * @param run
     *         the build that shows the detail
     * @param action
     *         the SCM forensics of a repository
     */
    @VisibleForTesting
    ForensicsDetail(final Run<?, ?> run, final ForensicsBuildAction action) {
        super(run);

        this.action = action;
    }

    @Override
    public String getIconClassName() {
        return ForensicsJobAction.ICON;
    }

    @Override
    public String getDisplayName() {
        return Messages.Detail_Forensics(action.getNumberOfFiles());
    }

    @Override
    public String getLink() {
        var request = Stapler.getCurrentRequest2();
        String rootPath = request == null ? "" : request.getContextPath();
        return rootPath + "/" + action.getOwner().getUrl() + action.getUrlName();
    }

    /**
     * Creates the details for the SCM forensics of a build.
     */
    @Extension
    @SuppressWarnings("rawtypes")
    public static class ForensicsDetailFactory extends DetailFactory<Run> {
        @Override
        public Class<Run> type() {
            return Run.class;
        }

        @NonNull
        @Override
        public List<? extends Detail> createFor(@NonNull final Run target) {
            Run<?, ?> run = target;
            return run.getActions(ForensicsBuildAction.class).stream()
                    .map(action -> new ForensicsDetail(run, action))
                    .toList();
        }
    }
}
