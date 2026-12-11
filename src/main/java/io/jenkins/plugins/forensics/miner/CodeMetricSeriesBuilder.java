package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.line.SeriesBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * Builds one x-axis point for the series of a line chart showing total number of lines of code for all files in the
 * repository.
 *
 * @author Giulia Del Bravo
 */
class CodeMetricSeriesBuilder extends SeriesBuilder<ForensicsBuildAction> {
    static final String LOC_KEY = "loc";
    static final String CHURN_KEY = "churn";

    @Override
    protected Map<String, Double> computeSeries(final ForensicsBuildAction current) {
        Map<String, Double> series = new HashMap<>();
        series.put(LOC_KEY, (double) current.getTotalLinesOfCode());
        series.put(CHURN_KEY, (double) current.getTotalChurn());

        return series;
    }
}
