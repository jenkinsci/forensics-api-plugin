package io.jenkins.plugins.forensics.miner;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import edu.hm.hafner.echarts.ChartModelConfiguration;
import hudson.model.Run;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link CommitStatisticsTrendChartProvider}.
 *
 * @author Ullrich Hafner
 */
class CommitStatisticsTrendChartProviderTest {
    private static final String REPOSITORY = "git https://github.com/jenkinsci/forensics-api-plugin.git";

    @Test
    void shouldUseDifferentIdThanForensicsProvider() {
        var provider = new CommitStatisticsTrendChartProvider();

        assertThat(provider.getId()).isNotEqualTo(new ForensicsTrendChartProvider().getId());
        assertThat(provider.getDisplayName()).isEqualTo(Messages.Metrics_DisplayName());
    }

    @Test
    void shouldHaveNoChartsWithoutResults() {
        assertThat(new CommitStatisticsTrendChartProvider().createCharts(createRun(1)))
                .isEmpty();
    }

    @Test
    void shouldCreateChartsOfSingleRepository() {
        var run = createRun(2, REPOSITORY);
        var previous = createRun(1, REPOSITORY);
        when(run.getPreviousBuild()).thenAnswer(i -> previous);

        var charts = new CommitStatisticsTrendChartProvider().createCharts(run);

        assertThat(charts).extracting(TrendChartDefinition::getId).containsExactly("delta", "count");
        assertThat(charts)
                .extracting(TrendChartDefinition::getDisplayName)
                .containsExactly(
                        Messages.Metrics_TrendChart_Commits_Delta(), Messages.Metrics_TrendChart_Commits_Count());
        assertThat(charts).extracting(TrendChartDefinition::isVisibleByDefault).containsExactly(true, false);
        assertThat(charts).allSatisfy(chart -> {
            assertThat(chart.getUrl()).isEmpty();
            assertThatJson(chart.createModel(new ChartModelConfiguration()))
                    .node("buildNumbers")
                    .isArray()
                    .containsExactly(1, 2);
        });
    }

    @Test
    void shouldHaveNoChartsForResultsOfSingleBuild() {
        var run = createRun(2, REPOSITORY);
        var previous = createRun(1, "git other");
        when(run.getPreviousBuild()).thenAnswer(i -> previous);

        assertThat(new CommitStatisticsTrendChartProvider().createCharts(run)).isEmpty();
    }

    @Test
    void shouldShowRepositoryInTitlesOfSeveralRepositories() {
        var other = "git https://github.com/jenkinsci/git-forensics-plugin.git";
        var run = createRun(2, REPOSITORY, other);
        var previous = createRun(1, other, REPOSITORY);
        when(run.getPreviousBuild()).thenAnswer(i -> previous);

        var charts = new CommitStatisticsTrendChartProvider().createCharts(run);

        assertThat(charts)
                .extracting(TrendChartDefinition::getId)
                .containsExactly("delta", "count", "delta-1", "count-1");
        assertThat(charts)
                .extracting(TrendChartDefinition::isVisibleByDefault)
                .containsExactly(true, false, false, false);
        assertThat(charts.get(2).getDisplayName())
                .isEqualTo(Messages.Metrics_TrendChart_Repository(Messages.Metrics_TrendChart_Commits_Delta(), other));
    }

    private Run<?, ?> createRun(final int number, final String... scmKeys) {
        Run<?, ?> run = mock(Run.class);
        when(run.getNumber()).thenReturn(number);
        when(run.getDisplayName()).thenReturn("#" + number);
        var actions = Arrays.stream(scmKeys)
                .map(scmKey -> new CommitStatisticsBuildAction(run, scmKey, new CommitStatistics()))
                .toList();
        when(run.getActions(CommitStatisticsBuildAction.class)).thenReturn(actions);
        return run;
    }
}
