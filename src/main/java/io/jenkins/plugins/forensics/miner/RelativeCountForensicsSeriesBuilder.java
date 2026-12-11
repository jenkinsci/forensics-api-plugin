package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * Builds one x-axis point for the series of a line chart showing the number of modified files, commits and
 * authors in the repository.
 *
 * @author Ullrich Hafner
 */
class RelativeCountForensicsSeriesBuilder extends SeriesBuilder<ForensicsBuildAction> {
    static final String AUTHORS_KEY = "authors";
    static final String FILES_KEY = "files";
    static final String COMMITS_KEY = "commits";

    @Override
    protected Map<String, Double> computeSeries(final ForensicsBuildAction current) {
        CommitStatistics commitStatistics;
        if (current.getTotalLinesOfCode() == 0) {
            commitStatistics = current.getResult().getLatestStatistics();
        } else {
            commitStatistics = current.getCommitStatistics();
        }
        return computeRelativeCountStatistics(commitStatistics);
    }

    static Map<String, Double> computeRelativeCountStatistics(final CommitStatistics commitStatistics) {
        Map<String, Double> series = new HashMap<>();
        series.put(AUTHORS_KEY, (double) commitStatistics.getAuthorCount());
        series.put(FILES_KEY, (double) commitStatistics.getFilesCount());
        series.put(COMMITS_KEY, (double) commitStatistics.getCommitCount());
        return series;
    }
}
