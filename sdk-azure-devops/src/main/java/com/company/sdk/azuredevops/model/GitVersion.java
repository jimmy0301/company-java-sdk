package com.company.sdk.azuredevops.model;

/** A branch, tag or commit to read from. */
public record GitVersion(String version, Type type) {

    public enum Type {
        BRANCH("branch"),
        COMMIT("commit"),
        TAG("tag");

        private final String apiValue;

        Type(String apiValue) {
            this.apiValue = apiValue;
        }

        public String apiValue() {
            return apiValue;
        }
    }

    public static GitVersion branch(String name) {
        return new GitVersion(name, Type.BRANCH);
    }

    public static GitVersion commit(String sha) {
        return new GitVersion(sha, Type.COMMIT);
    }

    public static GitVersion tag(String name) {
        return new GitVersion(name, Type.TAG);
    }
}
