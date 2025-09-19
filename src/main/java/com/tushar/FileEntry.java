package com.tushar;

public class FileEntry {
    private final String relativePath;
    private final String changeType;

    public FileEntry(String relativePath, String changeType) {
        this.relativePath = relativePath;
        this.changeType = changeType;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public String getChangeType() {
        return changeType;
    }
}