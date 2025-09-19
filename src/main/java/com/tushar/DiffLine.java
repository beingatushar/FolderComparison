package com.tushar;

public class DiffLine {
    public enum ChangeType { EQUAL, ADD, DELETE, CHANGE }

    private final ChangeType type;
    private final int oldLineNum;
    private final int newLineNum;
    private final String oldContent;
    private final String newContent;

    public DiffLine(ChangeType type, int oldLineNum, int newLineNum, String oldContent, String newContent) {
        this.type = type;
        this.oldLineNum = oldLineNum;
        this.newLineNum = newLineNum;
        this.oldContent = oldContent;
        this.newContent = newContent;
    }

    public ChangeType getType() {
        return type;
    }

    public int getOldLineNum() {
        return oldLineNum;
    }

    public int getNewLineNum() {
        return newLineNum;
    }

    public String getOldContent() {
        return oldContent;
    }

    public String getNewContent() {
        return newContent;
    }
}