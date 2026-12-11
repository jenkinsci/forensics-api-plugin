package io.jenkins.plugins.forensics.miner;

import static io.jenkins.plugins.forensics.miner.AddedVersusDeletedLinesForensicsSeriesBuilder.computeAddedVsDeletedSeries;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.Map;

/**
 * Builds one x-axis point for the series of a line chart showing the added and deleted lines per build.
 *
 * @author Ullrich Hafner
 */
class AddedVersusDeletedLinesCommitStatisticsSeriesBuilder extends SeriesBuilder<CommitStatisticsBuildAction> {
    @Override
    protected Map<String, Double> computeSeries(final CommitStatisticsBuildAction current) {
        return computeAddedVsDeletedSeries(current.getCommitStatistics());
    }
}
