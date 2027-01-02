package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import edu.hm.hafner.echarts.line.LinesChartModel;
import edu.umd.cs.findbugs.annotations.CheckForNull;
import hudson.model.InvisibleAction;
import hudson.model.Job;
import io.jenkins.plugins.echarts.AsyncConfigurableTrendChart;
import org.apache.commons.lang3.Strings;
import org.kohsuke.stapler.bind.JavaScriptMethod;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * This job action is responsible to render the historical trend of the commit statistics via its associated
 * 'floatingBox.jelly' view.
 *
 * @author Ullrich Hafner
 */
public class CommitStatisticsJobAction extends InvisibleAction implements AsyncConfigurableTrendChart {
    enum ChartType {
        DELTA,
        COUNT
    }

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final String scmKey;
    private final Job<?, ?> owner;

    CommitStatisticsJobAction(final Job<?, ?> owner, final String scmKey) {
        super();

        this.owner = owner;
        this.scmKey = scmKey;
    }

    @JavaScriptMethod
    @Override
    public String getConfigurableBuildTrendModel(final String configuration) {
        return OBJECT_MAPPER.writeValueAsString(createChartModel(configuration));
    }

    private LinesChartModel createChartModel(final String configuration) {
        ChartModelConfiguration modelConfiguration = ChartModelConfiguration.fromJson(configuration);

        var chart = getChart(configuration);

        var buildHistory = createBuildHistory();
        if (chart == ChartType.DELTA) {
            return new AddedVersusDeletedLinesTrendChart()
                    .create(
                            buildHistory,
                            modelConfiguration,
                            new AddedVersusDeletedLinesCommitStatisticsSeriesBuilder());
        }
        return new RelativeCountTrendChart()
                .create(buildHistory, modelConfiguration, new RelativeCountCommitStatisticsSeriesBuilder());
    }

    private ChartType getChart(final String configuration) {
        var type = getStringFromJson(configuration, "chartType", "delta");
        for (ChartType chartType : ChartType.values()) {
            if (Strings.CI.equals(type, chartType.name())) {
                return chartType;
            }
        }

        return ChartType.DELTA;
    }

    // TODO: why does this action not use the appropriate base class?
    private String getStringFromJson(final String json, final String property, final String defaultValue) {
        try {
            var typeNode = getPropertyAsNode(json, property);
            if (typeNode != null) {
                return typeNode.asString(defaultValue);
            }
        } catch (JacksonException exception) {
            // ignore
        }

        return defaultValue;
    }

    @CheckForNull
    private JsonNode getPropertyAsNode(final String json, final String property) throws JacksonException {
        var node = OBJECT_MAPPER.readValue(json, ObjectNode.class);
        return node.get(property);
    }

    private CommitStatisticsHistory createBuildHistory() {
        return new CommitStatisticsHistory(owner.getLastCompletedBuild(), scmKey);
    }

    @Override
    public boolean isTrendVisible() {
        return createBuildHistory().hasMultipleResults();
    }
}
