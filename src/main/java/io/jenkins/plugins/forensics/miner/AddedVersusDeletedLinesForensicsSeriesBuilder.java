package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * Builds one x-axis point for the series of a line chart showing the added and deleted lines per build.
 *
 * @author Ullrich Hafner
 */
class AddedVersusDeletedLinesForensicsSeriesBuilder extends SeriesBuilder<ForensicsBuildAction> {
    static final String ADDED = "added";
    static final String DELETED = "deleted";

    @Override
    protected Map<String, Double> computeSeries(final ForensicsBuildAction current) {
        return computeAddedVsDeletedSeries(current.getCommitStatistics());
    }

    static Map<String, Double> computeAddedVsDeletedSeries(final CommitStatistics commitStatistics) {
        Map<String, Double> series = new HashMap<>();
        series.put(ADDED, (double) commitStatistics.getAddedLines());
        series.put(DELETED, (double) commitStatistics.getDeletedLines());
        return series;
    }
}
