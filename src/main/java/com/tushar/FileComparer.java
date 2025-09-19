package com.tushar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FileComparer {
    public Map<String, Object> compareDirectories(Path newDir, Path oldDir) throws IOException {
        Map<String, Object> result = new HashMap<>();
        result.put("added", new ArrayList<String>());
        result.put("deleted", new ArrayList<String>());
        result.put("modified", new ArrayList<String>());
        result.put("unchanged", new ArrayList<String>());
        result.put("diffs", new HashMap<String, FileDiff>());

        try {
            Map<Path, Path> newFiles = Files.walk(newDir)
                    .filter(Files::isRegularFile)
                    .collect(Collectors.toMap(newDir::relativize, p -> p));

            Map<Path, Path> oldFiles = Files.walk(oldDir)
                    .filter(Files::isRegularFile)
                    .collect(Collectors.toMap(oldDir::relativize, p -> p));

            MessageDigest md5 = MessageDigest.getInstance("MD5");

            // Find added, modified, and unchanged files
            for (Map.Entry<Path, Path> newEntry : newFiles.entrySet()) {
                Path relativePath = newEntry.getKey();
                if (!oldFiles.containsKey(relativePath)) {
                    ((List<String>) result.get("added")).add(relativePath.toString());
                } else {
                    Path oldFilePath = oldFiles.get(relativePath);
                    byte[] newHash = md5.digest(Files.readAllBytes(newEntry.getValue()));
                    byte[] oldHash = md5.digest(Files.readAllBytes(oldFilePath));

                    if (!MessageDigest.isEqual(newHash, oldHash)) {
                        ((List<String>) result.get("modified")).add(relativePath.toString());
                        FileDiff diff = generateFileDiff(newEntry.getValue(), oldFilePath);
                        ((Map<String, FileDiff>) result.get("diffs")).put(relativePath.toString(), diff);
                    } else {
                        ((List<String>) result.get("unchanged")).add(relativePath.toString());
                    }
                }
            }

            // Find deleted files
            for (Path relativePath : oldFiles.keySet()) {
                if (!newFiles.containsKey(relativePath)) {
                    ((List<String>) result.get("deleted")).add(relativePath.toString());
                }
            }
        } catch (IOException | NoSuchAlgorithmException e) {
            throw new IOException("Failed to compare directories", e);
        }

        return result;
    }

    private FileDiff generateFileDiff(Path newFile, Path oldFile) throws IOException {
        List<String> oldLines = Files.readAllLines(oldFile, StandardCharsets.UTF_8);
        List<String> newLines = Files.readAllLines(newFile, StandardCharsets.UTF_8);

        List<DiffLine> diffLines = new ArrayList<>();
        int oldIdx = 0;
        int newIdx = 0;

        while (oldIdx < oldLines.size() || newIdx < newLines.size()) {
            if (oldIdx < oldLines.size() && newIdx < newLines.size() && oldLines.get(oldIdx).equals(newLines.get(newIdx))) {
                diffLines.add(new DiffLine(DiffLine.ChangeType.EQUAL, oldIdx + 1, newIdx + 1, oldLines.get(oldIdx), newLines.get(newIdx)));
                oldIdx++;
                newIdx++;
            } else {
                boolean foundMatch = false;
                for (int i = newIdx; i < newLines.size() && i < newIdx + 5; i++) {
                    if (oldIdx < oldLines.size() && oldLines.get(oldIdx).equals(newLines.get(i))) {
                        // Lines were added
                        for (int j = newIdx; j < i; j++) {
                            diffLines.add(new DiffLine(DiffLine.ChangeType.ADD, 0, j + 1, "", newLines.get(j)));
                        }
                        newIdx = i;
                        foundMatch = true;
                        break;
                    }
                }
                if (!foundMatch) {
                    for (int i = oldIdx; i < oldLines.size() && i < oldIdx + 5; i++) {
                        if (newIdx < newLines.size() && newLines.get(newIdx).equals(oldLines.get(i))) {
                            // Lines were deleted
                            for (int j = oldIdx; j < i; j++) {
                                diffLines.add(new DiffLine(DiffLine.ChangeType.DELETE, j + 1, 0, oldLines.get(j), ""));
                            }
                            oldIdx = i;
                            foundMatch = true;
                            break;
                        }
                    }
                }

                if (!foundMatch) {
                    // Lines are changed or insertions/deletions not caught by lookahead
                    if (oldIdx < oldLines.size() && newIdx < newLines.size()) {
                        diffLines.add(new DiffLine(DiffLine.ChangeType.CHANGE, oldIdx + 1, newIdx + 1, oldLines.get(oldIdx), newLines.get(newIdx)));
                        oldIdx++;
                        newIdx++;
                    } else if (oldIdx < oldLines.size()) {
                        diffLines.add(new DiffLine(DiffLine.ChangeType.DELETE, oldIdx + 1, 0, oldLines.get(oldIdx), ""));
                        oldIdx++;
                    } else if (newIdx < newLines.size()) {
                        diffLines.add(new DiffLine(DiffLine.ChangeType.ADD, 0, newIdx + 1, "", newLines.get(newIdx)));
                        newIdx++;
                    }
                }
            }
        }

        return new FileDiff(newFile.getFileName().toString(), diffLines);
    }
}