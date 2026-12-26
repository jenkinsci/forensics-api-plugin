package io.jenkins.plugins.forensics.miner;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import hudson.model.Run;
import io.jenkins.plugins.metrics.model.TileSize;
import io.jenkins.plugins.metrics.model.TrendChartDefinition;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests the class {@link ForensicsTrendChartProvider}.
 *
 * @author Ullrich Hafner
 */
class ForensicsTrendChartProviderTest {
    private static final String REPOSITORY = "git https://github.com/jenkinsci/forensics-api-plugin.git";

    @Test
    void shouldUseIdAndNameOfMetricsProvider() {
        var provider = new ForensicsTrendChartProvider();

        assertThat(provider.getId()).isEqualTo(ForensicsMetricsProvider.ID);
        assertThat(provider.getDisplayName()).isEqualTo(Messages.Metrics_DisplayName());
    }

    @Test
    void shouldHaveNoChartsWithoutResults() {
        assertThat(new ForensicsTrendChartProvider().createCharts(createRun())).isEmpty();
    }

    @Test
    void shouldHaveNoChartsForResultsOfSingleBuild() {
        var action = createAction("forensics", REPOSITORY);

        assertThat(new ForensicsTrendChartProvider().createCharts(createRunWithoutHistory(action)))
                .isEmpty();
    }

    @Test
    void shouldSkipChartsOfNewRepository() {
        var action = createAction("forensics-1", REPOSITORY);
        var run = createRunWithoutHistory(createAction("forensics", "git new"), action);
        addPreviousBuild(run, action);

        var charts = new ForensicsTrendChartProvider().createCharts(run);

        assertThat(charts)
                .extracting(TrendChartDefinition::getId)
                .containsExactly("forensics-1.count", "forensics-1.files", "forensics-1.loc", "forensics-1.delta");
        assertThat(charts.get(0).isVisibleByDefault()).isTrue();
    }

    @Test
    void shouldCreateChartsOfSingleRepository() {
        var charts = new ForensicsTrendChartProvider().createCharts(createRun(createAction("forensics", REPOSITORY)));

        assertThat(charts)
                .extracting(TrendChartDefinition::getId)
                .containsExactly("forensics.count", "forensics.files", "forensics.loc", "forensics.delta");
        assertThat(charts)
                .extracting(TrendChartDefinition::getDisplayName)
                .containsExactly(
                        Messages.Metrics_TrendChart_Count(),
                        Messages.Metrics_TrendChart_Files(),
                        Messages.Metrics_TrendChart_Loc(),
                        Messages.Metrics_TrendChart_Delta());
        assertThat(charts).allSatisfy(chart -> {
            assertThat(chart.getUrl()).contains("forensics");
            assertThat(chart.getDefaultSize()).isEqualTo(TileSize.SMALL);
        });
        assertThat(charts.get(0).isVisibleByDefault()).isTrue();
        assertThat(charts.subList(1, charts.size()))
                .allSatisfy(chart -> assertThat(chart.isVisibleByDefault()).isFalse());
    }

    @Test
    void shouldShowRepositoryInTitlesOfSeveralRepositories() {
        var other = "git https://github.com/jenkinsci/git-forensics-plugin.git";
        var charts = new ForensicsTrendChartProvider()
                .createCharts(createRun(createAction("forensics", REPOSITORY), createAction("forensics-1", other)));

        assertThat(charts).hasSize(8);
        assertThat(charts.get(0).getDisplayName())
                .isEqualTo(Messages.Metrics_TrendChart_Repository(Messages.Metrics_TrendChart_Count(), REPOSITORY));
        assertThat(charts.get(4).getId()).isEqualTo("forensics-1.count");
        assertThat(charts.get(4).getDisplayName())
                .isEqualTo(Messages.Metrics_TrendChart_Repository(Messages.Metrics_TrendChart_Count(), other));
        assertThat(charts.get(4).getUrl()).contains("forensics-1");
        assertThat(charts.subList(1, charts.size()))
                .allSatisfy(chart -> assertThat(chart.isVisibleByDefault()).isFalse());
    }

    private Run<?, ?> createRun(final ForensicsBuildAction... actions) {
        var run = createRunWithoutHistory(actions);
        addPreviousBuild(run, actions);
        return run;
    }

    private void addPreviousBuild(final Run<?, ?> run, final ForensicsBuildAction... actions) {
        Run<?, ?> previous = mock(Run.class);
        when(previous.getActions(ForensicsBuildAction.class)).thenReturn(List.of(actions));
        when(run.getPreviousBuild()).thenAnswer(i -> previous);
    }

    private Run<?, ?> createRunWithoutHistory(final ForensicsBuildAction... actions) {
        Run<?, ?> run = mock(Run.class);
        when(run.getActions(ForensicsBuildAction.class)).thenReturn(List.of(actions));
        for (ForensicsBuildAction action : actions) {
            when(action.getOwner()).thenAnswer(i -> run);
        }
        return run;
    }

    private ForensicsBuildAction createAction(final String urlName, final String scmKey) {
        var action = mock(ForensicsBuildAction.class);
        when(action.getUrlName()).thenReturn(urlName);
        when(action.getScmKey()).thenReturn(scmKey);
        return action;
    }
}
