package com.tushar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ReportGenerator {
    private final DiffReportGenerator diffGenerator = new DiffReportGenerator();

    public void generateReport(Path outputPath, Map<String, Object> comparisonResult, String appName, Path newDir, Path oldDir) throws IOException {
        StringBuilder html = new StringBuilder();

        // --- HTML Header with Tailwind CDN script and custom CSS ---
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("<meta charset=\"UTF-8\">\n");
        html.append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("<title>Folder Comparison Report</title>\n");
        html.append("<script src=\"https://cdn.tailwindcss.com\"></script>\n");
        html.append("<style>\n");
        html.append("  .text-wrap-balance { text-wrap: balance; }\n");
        html.append("  .text-wrap-pretty { text-wrap: pretty; }\n");
        html.append("</style>\n");
        html.append("<script>\n");
        html.append("  tailwind.config = {\n");
        html.append("    theme: {\n");
        html.append("      extend: {\n");
        html.append("        colors: {\n");
        html.append("          added: '#10B981',\n");
        html.append("          deleted: '#EF4444',\n");
        html.append("          modified: '#F59E0B',\n");
        html.append("        }\n");
        html.append("      }\n");
        html.append("    }\n");
        html.append("  }\n");
        html.append("</script>\n");
        html.append("</head>\n");
        html.append("<body class=\"bg-gray-50 text-gray-800 font-sans p-8\">\n");

        // Main Content (using Tailwind classes)
        html.append("<div class=\"container mx-auto max-w-4xl bg-white rounded-lg shadow-lg p-6 space-y-6\">\n");
        html.append("<h1 class=\"text-4xl font-bold text-gray-900 mb-4\">Folder Comparison Report</h1>\n");

        html.append("<div class=\"grid grid-cols-1 md:grid-cols-2 gap-4 text-sm font-mono\">\n");
        html.append("<div class=\"p-4 bg-gray-100 rounded-lg\"><strong>Application:</strong> ").append(appName).append("</div>\n");
        html.append("<div class=\"p-4 bg-gray-100 rounded-lg\"><strong>Generated On:</strong> ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).append("</div>\n");
        html.append("<div class=\"p-4 bg-gray-100 rounded-lg\"><strong>Old Folder:</strong> <span class=\"break-all\">").append(oldDir.toAbsolutePath()).append("</span></div>\n");
        html.append("<div class=\"p-4 bg-gray-100 rounded-lg\"><strong>New Folder:</strong> <span class=\"break-all\">").append(newDir.toAbsolutePath()).append("</span></div>\n");
        html.append("</div>\n");

        // Summary of Changes
        html.append("<h2 class=\"text-2xl font-semibold border-b pb-2 mt-8\">Summary of Changes</h2>\n");
        html.append("<div class=\"grid grid-cols-1 md:grid-cols-4 gap-4 text-center\">\n");
        html.append("<div class=\"p-4 bg-green-100 text-green-700 rounded-lg\"><strong class=\"text-xl\">").append(((List<String>) comparisonResult.get("added")).size()).append("</strong><p>Files Added</p></div>\n");
        html.append("<div class=\"p-4 bg-red-100 text-red-700 rounded-lg\"><strong class=\"text-xl\">").append(((List<String>) comparisonResult.get("deleted")).size()).append("</strong><p>Files Deleted</p></div>\n");
        html.append("<div class=\"p-4 bg-yellow-100 text-yellow-700 rounded-lg\"><strong class=\"text-xl\">").append(((List<String>) comparisonResult.get("modified")).size()).append("</strong><p>Files Modified</p></div>\n");
        html.append("<div class=\"p-4 bg-gray-100 text-gray-700 rounded-lg\"><strong class=\"text-xl\">").append(((List<String>) comparisonResult.get("unchanged")).size()).append("</strong><p>Files Unchanged</p></div>\n");
        html.append("</div>\n");

        // Detailed Lists
        html.append("<div class=\"space-y-4\">\n");

        // Build and display folder hierarchy with all file types
        FolderEntry root = buildFolderHierarchy(comparisonResult);
        html.append(generateHierarchyHtml(root, newDir, oldDir, outputPath.getParent(), 0, comparisonResult));

        html.append("</div>\n");
        html.append("</div>\n");
        html.append("</body>\n");
        html.append("</html>\n");

        Files.write(outputPath, html.toString().getBytes());
    }

    private FolderEntry buildFolderHierarchy(Map<String, Object> comparisonResult) {
        FolderEntry root = new FolderEntry("root");

        List<String> addedFiles = (List<String>) comparisonResult.get("added");
        List<String> deletedFiles = (List<String>) comparisonResult.get("deleted");
        List<String> modifiedFiles = (List<String>) comparisonResult.get("modified");
        List<String> unchangedFiles = (List<String>) comparisonResult.get("unchanged");

        addFilesToHierarchy(root, addedFiles, "added");
        addFilesToHierarchy(root, deletedFiles, "deleted");
        addFilesToHierarchy(root, modifiedFiles, "modified");
        addFilesToHierarchy(root, unchangedFiles, "unchanged");

        return root;
    }

    private void addFilesToHierarchy(FolderEntry root, List<String> filePaths, String changeType) {
        for (String filePath : filePaths) {
            String[] parts = filePath.split("/");
            FolderEntry currentFolder = root;
            for (int i = 0; i < parts.length - 1; i++) {
                currentFolder = currentFolder.getSubFolders().computeIfAbsent(parts[i], FolderEntry::new);
            }
            currentFolder.getFiles().add(new FileEntry(filePath, changeType));
        }
    }

    private String generateHierarchyHtml(FolderEntry folder, Path newDir, Path oldDir, Path outputDir, int level, Map<String, Object> comparisonResult) throws IOException {
        StringBuilder html = new StringBuilder();

        // Sort files by change type and then alphabetically
        folder.getFiles().sort((a, b) -> {
            int typeCompare = a.getChangeType().compareTo(b.getChangeType());
            if (typeCompare != 0) {
                return typeCompare;
            }
            return a.getRelativePath().compareTo(b.getRelativePath());
        });

        for (FileEntry file : folder.getFiles()) {
            String colorClass = "text-gray-600";
            String icon = "";
            String linkHtmlStart = "";
            String linkHtmlEnd = "";
            String diffLink = "";

            if (file.getChangeType().equals("deleted")) {
                colorClass = "text-red-600";
                icon = "-";
                // Added newDir and oldDir as arguments
                diffLink = diffGenerator.generateSimpleReport(file.getRelativePath(), "deleted", outputDir, oldDir, newDir);
            } else if (file.getChangeType().equals("modified")) {
                colorClass = "text-yellow-600";
                icon = "~";
                Path newFilePath = newDir.resolve(file.getRelativePath());
                Path oldFilePath = oldDir.resolve(file.getRelativePath());
                diffLink = diffGenerator.generate(newFilePath, oldFilePath, (FileDiff) ((Map<String, FileDiff>) comparisonResult.get("diffs")).get(file.getRelativePath()), outputDir);
            } else if (file.getChangeType().equals("added")) {
                colorClass = "text-green-600";
                icon = "+";
                // Added newDir and oldDir as arguments
                diffLink = diffGenerator.generateSimpleReport(file.getRelativePath(), "added", outputDir, oldDir, newDir);
            } else if (file.getChangeType().equals("unchanged")) {
                colorClass = "text-gray-600";
                icon = "o"; // 'o' for same/unchanged
                // Added newDir and oldDir as arguments
                diffLink = diffGenerator.generateSimpleReport(file.getRelativePath(), "unchanged", outputDir, oldDir, newDir);
            }

            linkHtmlStart = String.format("<a href=\"%s\" target=\"_blank\" class=\"underline\">", diffLink);
            linkHtmlEnd = "</a>";

            html.append(String.format("<div class=\"ml-%d flex items-center space-x-2 py-1\">", level * 4));
            html.append(String.format("<span class=\"font-bold %s\">%s</span>", colorClass, icon));
            html.append(String.format("<span class=\"font-semibold %s text-wrap-pretty\">%s%s%s</span>", colorClass, linkHtmlStart, file.getRelativePath(), linkHtmlEnd));
            html.append("</div>\n");
        }

        for (Map.Entry<String, FolderEntry> subFolderEntry : folder.getSubFolders().entrySet()) {
            html.append(String.format("<div class=\"ml-%d mt-2 mb-1\">", level * 4));
            html.append(String.format("<div class=\"font-bold text-gray-900\">%s/</div>", subFolderEntry.getKey()));
            html.append(generateHierarchyHtml(subFolderEntry.getValue(), newDir, oldDir, outputDir, level + 1, comparisonResult));
            html.append("</div>\n");
        }

        return html.toString();
    }
}