package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.miner.RelativeCountForensicsSeriesBuilder.computeRelativeCountStatistics;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.Map;

/**
 * Builds one x-axis point for the series of a line chart showing the number of modified files, commits and authors in
 * the repository.
 *
 * @author Ullrich Hafner
 */
class RelativeCountCommitStatisticsSeriesBuilder extends SeriesBuilder<CommitStatisticsBuildAction> {
    @Override
    protected Map<String, Double> computeSeries(final CommitStatisticsBuildAction current) {
        return computeRelativeCountStatistics(current.getCommitStatistics());
    }
}
