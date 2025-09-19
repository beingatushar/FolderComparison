package com.tushar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class FolderEntry {
    private final String name;
    private final List<FileEntry> files = new ArrayList<>();
    private final Map<String, FolderEntry> subFolders = new TreeMap<>();

    public FolderEntry(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public List<FileEntry> getFiles() {
        return files;
    }

    public Map<String, FolderEntry> getSubFolders() {
        return subFolders;
    }
}