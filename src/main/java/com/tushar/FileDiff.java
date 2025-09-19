package com.tushar;

import java.util.List;

public class FileDiff {
    private final String fileName;
    private final List<DiffLine> diffLines;

    public FileDiff(String fileName, List<DiffLine> diffLines) {
        this.fileName = fileName;
        this.diffLines = diffLines;
    }

    public String getFileName() {
        return fileName;
    }

    public List<DiffLine> getDiffLines() {
        return diffLines;
    }
}