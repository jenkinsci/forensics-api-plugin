package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.BuildResult;
import hudson.model.Run;
import io.jenkins.plugins.echarts.BuildActionIterator;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import io.jenkins.plugins.metrics.model.TrendChartProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import org.jenkinsci.plugins.variant.OptionalExtension;

/**
 * Provides the trend charts of the forensics plugins for the trend dashboard of the metrics aggregation plugin. For
 * each repository, there are the same charts as in the job page: the number of files, the lines of code and the churn,
 * the added and deleted lines, and the number of authors, commits, and modified files. Only the latter chart of the
 * first repository is shown by default, the other charts can be added by the user. The charts of a repository are
 * available as soon as at least two builds have results.
 *
 * @author Ullrich Hafner
 */
@OptionalExtension(requirePlugins = "metrics-aggregation", ordinal = -40)
public class ForensicsTrendChartProvider extends TrendChartProvider {
    static final String FILES = "files";
    static final String LOC = "loc";
    static final String DELTA = "delta";
    static final String COUNT = "count";

    @Override
    public String getId() {
        return ForensicsMetricsProvider.ID;
    }

    @Override
    public String getDisplayName() {
        return Messages.Metrics_DisplayName();
    }

    @Override
    public List<TrendChartDefinition> createCharts(final Run<?, ?> run) {
        var actions = run.getActions(ForensicsBuildAction.class);

        List<TrendChartDefinition> charts = new ArrayList<>();
        for (ForensicsBuildAction action : actions) {
            var history = createHistory(action);
            if (!hasPreviousResult(history)) {
                continue;
            }
            var url = Optional.ofNullable(action.getUrlName()).orElse(ForensicsJobAction.FORENSICS_ID);
            var prefix = url + ".";
            var title = new TitleFactory(action, actions.size() > 1);

            var count = new TrendChartDefinition(
                            prefix + COUNT,
                            title.create(Messages.Metrics_TrendChart_Count()),
                            configuration -> new RelativeCountTrendChart()
                                    .create(history, configuration, new RelativeCountForensicsSeriesBuilder()))
                    .withUrl(url);
            charts.add(charts.isEmpty() ? count : count.hiddenByDefault());
            charts.add(new TrendChartDefinition(
                            prefix + FILES,
                            title.create(Messages.Metrics_TrendChart_Files()),
                            configuration -> new FilesCountTrendChart().create(history, configuration))
                    .withUrl(url)
                    .hiddenByDefault());
            charts.add(new TrendChartDefinition(
                            prefix + LOC,
                            title.create(Messages.Metrics_TrendChart_Loc()),
                            configuration -> new CodeMetricTrendChart().create(history, configuration))
                    .withUrl(url)
                    .hiddenByDefault());
            charts.add(new TrendChartDefinition(
                            prefix + DELTA,
                            title.create(Messages.Metrics_TrendChart_Delta()),
                            configuration -> new AddedVersusDeletedLinesTrendChart()
                                    .create(
                                            history,
                                            configuration,
                                            new AddedVersusDeletedLinesForensicsSeriesBuilder()))
                    .withUrl(url)
                    .hiddenByDefault());
        }
        return charts;
    }

    // a trend needs at least two builds, older builds are not loaded
    private boolean hasPreviousResult(final Iterable<? extends BuildResult<ForensicsBuildAction>> history) {
        var results = history.iterator();
        results.next(); // the result of the current build is always available
        return results.hasNext();
    }

    // the history of the results of the same repository, starting with the specified action
    private Iterable<? extends BuildResult<ForensicsBuildAction>> createHistory(final ForensicsBuildAction action) {
        var scmKey = action.getScmKey();
        Predicate<ForensicsBuildAction> sameRepository = other -> scmKey.equals(other.getScmKey());
        return () -> new BuildActionIterator<>(ForensicsBuildAction.class, Optional.of(action), sameRepository);
    }

    /**
     * Creates the titles of the charts. If there are several repositories, the title contains the repository.
     */
    private static final class TitleFactory {
        private final String scmKey;
        private final boolean showRepository;

        TitleFactory(final ForensicsBuildAction action, final boolean showRepository) {
            this.scmKey = action.getScmKey();
            this.showRepository = showRepository;
        }

        String create(final String chart) {
            if (showRepository) {
                return Messages.Metrics_TrendChart_Repository(chart, scmKey);
            }
            return chart;
        }
    }
}
