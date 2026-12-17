package io.jenkins.plugins.forensics.reference;

import edu.hm.hafner.util.VisibleForTesting;
import edu.umd.cs.findbugs.annotations.CheckForNull;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Run;
import java.util.List;
import jenkins.model.details.Detail;
import jenkins.model.details.DetailFactory;
import org.kohsuke.stapler.Stapler;

/**
 * Shows the reference build of a build in the details of the build page.
 */
public class ReferenceBuildDetail extends Detail {
    private final ReferenceBuild action;

    /**
     * Creates a new instance of {@link ReferenceBuildDetail}.
     *
     * @param run
     *         the build that shows the detail
     * @param action
     *         the reference build of this build
     */
    @VisibleForTesting
    ReferenceBuildDetail(final Run<?, ?> run, final ReferenceBuild action) {
        super(run);

        this.action = action;
    }

    @Override
    public String getIconClassName() {
        return "symbol-locate plugin-ionicons-api";
    }

    @Override
    public String getDisplayName() {
        if (!action.hasReferenceBuild()) {
            return Messages.Detail_NotFound();
        }
        return action.getReferenceBuild()
                .map(run -> Messages.Detail_Found(run.getFullDisplayName()))
                .orElseGet(() -> Messages.Detail_Deleted(action.getReferenceBuildId()));
    }

    /**
     * Returns the link to the reference build, or to the log messages of the search if there is no reference build.
     *
     * @return the link
     */
    @Override
    public String getLink() {
        return getRootPath()
                + action.getReferenceBuild()
                        .map(Run::getUrl)
                        .orElseGet(() -> ((Run<?, ?>) getObject()).getUrl() + action.getUrlName());
    }

    private static String getRootPath() {
        var request = Stapler.getCurrentRequest2();
        return (request == null ? "" : request.getContextPath()) + "/";
    }

    /**
     * Creates the details for the reference build of a build.
     */
    @Extension
    @SuppressWarnings("rawtypes")
    public static class ReferenceBuildDetailFactory extends DetailFactory<Run> {
        @Override
        public Class<Run> type() {
            return Run.class;
        }

        @NonNull
        @Override
        public List<? extends Detail> createFor(@NonNull final Run target) {
            @CheckForNull ReferenceBuild action = target.getAction(ReferenceBuild.class);
            if (action == null) {
                return List.of();
            }
            return List.of(new ReferenceBuildDetail(target, action));
        }
    }
}
