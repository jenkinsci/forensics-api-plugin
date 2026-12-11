package io.jenkins.plugins.forensics.miner;

import edu.hm.hafner.coverage.FileNode;
import edu.hm.hafner.coverage.Metric;
import edu.hm.hafner.coverage.ModuleNode;
import edu.hm.hafner.coverage.Node;
import edu.hm.hafner.coverage.Value;
import edu.hm.hafner.util.FilteredLog;
import hudson.model.Run;
import io.jenkins.plugins.metrics.model.FolderValues;
import io.jenkins.plugins.metrics.model.MetricsProvider;
import io.jenkins.plugins.metrics.model.PathNormalizer;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jenkinsci.plugins.variant.OptionalExtension;

/**
 * Provides the metrics of the forensics plugins for the metrics aggregation plugin: the number of authors and commits and the code churn of each file.
 * The number of distinct authors and commits of the project and its folders are provided as folder values.
 * The paths of the files are relative to the root of the repository, so the repository needs to be checked out into
 * the root of the workspace.
 *
 * @author Ullrich Hafner
 */
@OptionalExtension(requirePlugins = "metrics-aggregation")
public class ForensicsMetricsProvider extends MetricsProvider {
    static final String ID = "forensics";

    private final PathNormalizer normalizer = new PathNormalizer();

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return Messages.Metrics_DisplayName();
    }

    @Override
    public Set<Metric> getProvidedMetrics() {
        return EnumSet.of(Metric.AUTHORS, Metric.COMMITS, Metric.CODE_CHURN);
    }

    @Override
    public Node createTree(final Run<?, ?> run, final FilteredLog log) {
        var root = new ModuleNode(getDisplayName());
        getFileStatistics(run).stream().map(this::createFile).forEach(root::addChild);
        return root;
    }

    /**
     * Computes the number of distinct authors and commits of the project and of each folder. A commit or author is
     * part of the statistics of every changed file, so these values are not the sum of the values of the files.
     *
     * @param run the build to get the metrics for
     * @param paths the relative paths of the files of the tree mapped to their paths in the aggregated tree
     * @param log the logger for messages and errors
     * @return the values of the folders
     */
    @Override
    public FolderValues createFolderValues(
            final Run<?, ?> run, final Map<String, String> paths, final FilteredLog log) {
        Map<String, Set<String>> commits = new HashMap<>();
        Map<String, Set<String>> authors = new HashMap<>();
        for (FileStatistics statistics : getFileStatistics(run)) {
            Optional.ofNullable(paths.get(normalizer.normalize(statistics.getFileName())))
                    .map(this::getFolders)
                    .orElse(List.of())
                    .forEach(folder -> addCommits(
                            statistics.getCommits(),
                            commits.computeIfAbsent(folder, key -> new HashSet<>()),
                            authors.computeIfAbsent(folder, key -> new HashSet<>())));
        }
        Map<String, List<Value>> values = new HashMap<>();
        commits.forEach((folder, ids) -> values.put(
                folder,
                List.of(new Value(Metric.AUTHORS, authors.get(folder).size()), new Value(Metric.COMMITS, ids.size()))));
        return new FolderValues(values);
    }

    private void addCommits(
            final List<CommitDiffItem> commitsOfFile, final Set<String> commits, final Set<String> authors) {
        for (CommitDiffItem commit : commitsOfFile) {
            commits.add(commit.getId());
            authors.add(commit.getAuthor());
        }
    }

    // Returns the root and all parent folders of the specified file
    private List<String> getFolders(final String path) {
        List<String> folders = new ArrayList<>();
        folders.add(FolderValues.ROOT);
        int index = path.indexOf('/');
        while (index > 0) {
            folders.add(path.substring(0, index));
            index = path.indexOf('/', index + 1);
        }
        return folders;
    }

    private List<FileStatistics> getFileStatistics(final Run<?, ?> run) {
        return run.getActions(ForensicsBuildAction.class).stream()
                .map(ForensicsBuildAction::getResult)
                .flatMap(statistics -> statistics.getFileStatistics().stream())
                .toList();
    }

    private FileNode createFile(final FileStatistics statistics) {
        var path = normalizer.normalize(statistics.getFileName());
        var file = new FileNode(normalizer.getFileName(path), path);
        file.addValue(new Value(Metric.AUTHORS, statistics.getNumberOfAuthors()));
        file.addValue(new Value(Metric.COMMITS, statistics.getNumberOfCommits()));
        file.addValue(new Value(Metric.CODE_CHURN, statistics.getAbsoluteChurn()));
        return file;
    }
}
