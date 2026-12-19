package com.company.sdk.azuredevops;

import static com.company.sdk.azuredevops.AzureDevOpsHttp.query;
import static com.company.sdk.azuredevops.AzureDevOpsHttp.seg;

import com.company.sdk.azuredevops.model.FileChange;
import com.company.sdk.azuredevops.model.FileVersions;
import com.company.sdk.azuredevops.model.GitItem;
import com.company.sdk.azuredevops.model.GitVersion;
import com.company.sdk.azuredevops.model.Repository;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Repositories, file contents and branch/commit comparison. Repository can be given by name or id. */
public class RepositoryApi {

    private static final int COMPARE_PAGE = 1000;
    private static final int MAX_PAGES = 100;

    private final AzureDevOpsHttp http;

    RepositoryApi(AzureDevOpsHttp http) {
        this.http = http;
    }

    public List<Repository> list() {
        return http.json("/git/repositories", query(), Repositories.class).value();
    }

    public Repository get(String repository) {
        return http.json("/git/repositories/" + seg(repository), query(), Repository.class);
    }

    /** Lists files and folders under {@code scopePath} (recursive) at the given version. */
    public List<GitItem> listItems(String repository, String scopePath, GitVersion version) {
        Map<String, String> q = query("scopePath", scopePath, "recursionLevel", "Full");
        q.putAll(versionQuery("versionDescriptor.version", "versionDescriptor.versionType", version));
        return http.json("/git/repositories/" + seg(repository) + "/items", q, Items.class)
                .value();
    }

    /** Raw bytes of a file at the given version. Throws {@link AzureDevOpsException} (404) if it does not exist. */
    public byte[] fileContent(String repository, String path, GitVersion version) {
        Map<String, String> q = query("path", path, "$format", "octetStream");
        q.putAll(versionQuery("versionDescriptor.version", "versionDescriptor.versionType", version));
        return http.bytes("/git/repositories/" + seg(repository) + "/items", q);
    }

    public String fileText(String repository, String path, GitVersion version) {
        return new String(fileContent(repository, path, version), StandardCharsets.UTF_8);
    }

    /** Files that differ between two versions (the change list only; no content). */
    public List<FileChange> compare(String repository, GitVersion base, GitVersion target) {
        List<FileChange> out = new ArrayList<>();
        for (int page = 0, skip = 0; page < MAX_PAGES; page++, skip += COMPARE_PAGE) {
            Map<String, String> q = query("$top", COMPARE_PAGE, "$skip", skip);
            q.putAll(versionQuery("baseVersion", "baseVersionType", base));
            q.putAll(versionQuery("targetVersion", "targetVersionType", target));
            CommitDiffs diffs = http.json("/git/repositories/" + seg(repository) + "/diffs/commits", q, CommitDiffs.class);
            if (diffs.changes() != null) {
                for (Change c : diffs.changes()) {
                    if (c.item() != null && !Boolean.TRUE.equals(c.item().isFolder())) {
                        out.add(new FileChange(
                                c.item().path(), c.originalPath(), c.changeType(), base.version(), target.version()));
                    }
                }
            }
            if (diffs.changes() == null
                    || diffs.changes().isEmpty()
                    || Boolean.TRUE.equals(diffs.allChangesIncluded())) {
                break;
            }
        }
        return out;
    }

    /** Both versions of one changed file; the missing side of an added/deleted file is null. */
    public FileVersions fileVersions(String repository, FileChange change, GitVersion base, GitVersion target) {
        byte[] before = change.isAdded() ? null : fileContent(repository, change.beforePath(), base);
        byte[] after = change.isDeleted() ? null : fileContent(repository, change.path(), target);
        return new FileVersions(change, before, after);
    }

    /** Query parameters naming a version, e.g. {@code versionDescriptor.version} + {@code versionDescriptor.versionType}. */
    static Map<String, String> versionQuery(String versionKey, String typeKey, GitVersion v) {
        if (v == null) {
            return Map.of();
        }
        return query(versionKey, v.version(), typeKey, v.type().apiValue());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Repositories(List<Repository> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Items(List<GitItem> value) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Change(String changeType, GitItem item, String originalPath) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record CommitDiffs(List<Change> changes, Boolean allChangesIncluded) {}
}
