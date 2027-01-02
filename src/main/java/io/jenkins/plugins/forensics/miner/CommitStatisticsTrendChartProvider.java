package io.jenkins.plugins.forensics.miner;

import hudson.model.Run;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import io.jenkins.plugins.metrics.model.TrendChartProvider;
import java.util.ArrayList;
import java.util.List;
import org.jenkinsci.plugins.variant.OptionalExtension;

/**
 * Provides the trend charts of the commit statistics (step {@code gitDiffStat}) for the trend dashboard of the metrics
 * aggregation plugin. For each repository, there are the same charts as in the job page: the added and deleted lines,
 * and the number of authors, commits, and modified files. Only the first chart of the first repository is shown by
 * default, the other charts can be added by the user. The charts of a repository are available as soon as at least two
 * builds have results. The charts have no link since there is no page with details.
 *
 * @author Ullrich Hafner
 */
@OptionalExtension(requirePlugins = "metrics-aggregation", ordinal = -41)
public class CommitStatisticsTrendChartProvider extends TrendChartProvider {
    static final String ID = "commit-statistics";
    static final String DELTA = "delta";
    static final String COUNT = "count";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return Messages.Metrics_DisplayName();
    }

    @Override
    public List<TrendChartDefinition> createCharts(final Run<?, ?> run) {
        var actions = run.getActions(CommitStatisticsBuildAction.class);

        List<TrendChartDefinition> charts = new ArrayList<>();
        for (int i = 0; i < actions.size(); i++) {
            var scmKey = actions.get(i).getScmKey();
            var history = new CommitStatisticsHistory(run, scmKey);
            if (!history.hasMultipleResults()) {
                continue;
            }
            var suffix = i == 0 ? "" : "-" + i;
            var showRepository = actions.size() > 1;

            var delta = new TrendChartDefinition(
                    DELTA + suffix,
                    createTitle(Messages.Metrics_TrendChart_Commits_Delta(), scmKey, showRepository),
                    configuration -> new AddedVersusDeletedLinesTrendChart()
                            .create(
                                    history,
                                    configuration,
                                    new AddedVersusDeletedLinesCommitStatisticsSeriesBuilder()));
            charts.add(charts.isEmpty() ? delta : delta.hiddenByDefault());
            charts.add(new TrendChartDefinition(
                            COUNT + suffix,
                            createTitle(Messages.Metrics_TrendChart_Commits_Count(), scmKey, showRepository),
                            configuration -> new RelativeCountTrendChart()
                                    .create(history, configuration, new RelativeCountCommitStatisticsSeriesBuilder()))
                    .hiddenByDefault());
        }
        return charts;
    }

    private String createTitle(final String chart, final String scmKey, final boolean showRepository) {
        if (showRepository) {
            return Messages.Metrics_TrendChart_Repository(chart, scmKey);
        }
        return chart;
    }
}
