package com.tushar;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class DiffReportGenerator {
    private static final String DIFF_REPORT_TEMPLATE = "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "    <meta charset=\"utf-8\">\n" +
            "    <title>File Comparison - %s</title>\n" +
            "    <script src=\"https://cdn.tailwindcss.com\"></script>\n" +
            "    <style>\n" +
            "        .diff-word-add { background-color: #aaffaa; }\n" +
            "        .diff-word-remove { background-color: #ffaaaa; }\n" +
            "        .line-number { \n" +
            "            user-select: none;\n" +
            "            -webkit-user-select: none;\n" +
            "            -moz-user-select: none;\n" +
            "            -ms-user-select: none;\n" +
            "        }\n" +
            "        .pre-wrap { white-space: pre-wrap; word-break: break-all; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body class=\"bg-gray-100 font-mono text-sm p-4\">\n" +
            "    <div class=\"bg-white rounded-lg shadow-md p-6 mb-4\">\n" +
            "        <h1 class=\"text-2xl font-bold mb-2\">File Diff: %s</h1>\n" +
            "        <p class=\"text-gray-600 mb-1\"><span class=\"font-semibold\">Old Path:</span> %s</p>\n" +
            "        <p class=\"text-gray-600 mb-4\"><span class=\"font-semibold\">New Path:</span> %s</p>\n" +
            "        <p class=\"text-sm text-gray-500\">Old Timestamp: %s</p>\n" +
            "        <p class=\"text-sm text-gray-500\">New Timestamp: %s</p>\n" +
            "    </div>\n" +
            "    <div class=\"bg-white rounded-lg shadow-md overflow-hidden\">\n" +
            "        <div class=\"grid grid-cols-2 bg-gray-200 font-bold text-center border-b border-gray-300\">\n" +
            "            <div class=\"p-2\">Old Version</div>\n" +
            "            <div class=\"p-2\">New Version</div>\n" +
            "        </div>\n" +
            "        <pre class=\"overflow-auto p-2 pre-wrap\">%s</pre>\n" +
            "    </div>\n" +
            "</body>\n" +
            "</html>";

    private static final String SIMPLE_REPORT_TEMPLATE = "<!DOCTYPE html>\n" +
            "<html>\n" +
            "<head>\n" +
            "    <meta charset=\"utf-8\">\n" +
            "    <title>File Status: %s</title>\n" +
            "    <script src=\"https://cdn.tailwindcss.com\"></script>\n" +
            "    <style>\n" +
            "        .pre-wrap { white-space: pre-wrap; word-break: break-all; }\n" +
            "    </style>\n" +
            "</head>\n" +
            "<body class=\"bg-gray-100 font-sans p-8\">\n" +
            "    <div class=\"container mx-auto max-w-4xl bg-white rounded-lg shadow-md p-6\">\n" +
            "        <h1 class=\"text-3xl font-bold mb-4\">File Status: %s</h1>\n" +
            "        <p class=\"text-gray-700 mb-2\"><span class=\"font-semibold\">File Path:</span> %s</p>\n" +
            "        <p class=\"text-gray-700\"><span class=\"font-semibold\">Status:</span> <span class=\"font-bold %s\">%s</span></p>\n" +
            "        <div class=\"mt-4 p-4 bg-gray-100 rounded-lg overflow-auto pre-wrap\">%s</div>\n" +
            "    </div>\n" +
            "</body>\n" +
            "</html>";

    // List of common text file extensions
    private static final List<String> TEXT_FILE_EXTENSIONS = Arrays.asList(
            "txt", "java", "ts", "tsx", "js", "jsx", "html", "css", "md", "json", "xml",
            "log", "properties", "sh", "bat", "yml", "yaml", "ini", "sql"
    );

    public String generate(Path newFile, Path oldFile, FileDiff diff, Path outputDir) throws IOException {
        Path diffsSubDir = outputDir.resolve("diffs");
        Files.createDirectories(diffsSubDir);

        String safeFilename = diff.getFileName().replace('/', '_').replace('\\', '_');
        Path outputPath = diffsSubDir.resolve(safeFilename + ".html");

        StringBuilder diffHtmlContent = new StringBuilder();
        if (isTextFile(newFile) && isTextFile(oldFile)) {
            for (DiffLine line : diff.getDiffLines()) {
                String oldLineNum = line.getOldLineNum() > 0 ? String.valueOf(line.getOldLineNum()) : " ";
                String newLineNum = line.getNewLineNum() > 0 ? String.valueOf(line.getNewLineNum()) : " ";

                switch (line.getType()) {
                    case EQUAL:
                        diffHtmlContent.append(String.format("<div class=\"grid grid-cols-2\"><div class=\"flex\"><span class=\"w-8 line-number text-right text-gray-400 mr-2\">%s</span><span class=\"flex-1\">%s</span></div><div class=\"flex\"><span class=\"w-8 line-number text-right text-gray-400 mr-2\">%s</span><span class=\"flex-1\">%s</span></div></div>\n",
                                oldLineNum, escapeHtml(line.getOldContent()), newLineNum, escapeHtml(line.getNewContent())));
                        break;
                    case ADD:
                        diffHtmlContent.append(String.format("<div class=\"grid grid-cols-2 bg-green-100\"><div class=\"flex\"><span class=\"w-8 line-number text-right text-gray-400 mr-2\">%s</span><span class=\"flex-1\">%s</span></div><div class=\"flex\"><span class=\"w-8 line-number text-right text-green-600 mr-2\">%s</span><span class=\"flex-1\">+ %s</span></div></div>\n",
                                " ", " ", newLineNum, escapeHtml(line.getNewContent())));
                        break;
                    case DELETE:
                        diffHtmlContent.append(String.format("<div class=\"grid grid-cols-2 bg-red-100\"><div class=\"flex\"><span class=\"w-8 line-number text-right text-red-600 mr-2\">%s</span><span class=\"flex-1\">- %s</span></div><div class=\"flex\"><span class=\"w-8 line-number text-right text-gray-400 mr-2\">%s</span><span class=\"flex-1\">%s</span></div></div>\n",
                                oldLineNum, escapeHtml(line.getOldContent()), " ", " "));
                        break;
                    case CHANGE:
                        String[] oldWords = line.getOldContent().split("\\s+");
                        String[] newWords = line.getNewContent().split("\\s+");
                        diffHtmlContent.append(String.format("<div class=\"grid grid-cols-2 bg-yellow-100\"><div class=\"flex\"><span class=\"w-8 line-number text-right text-yellow-600 mr-2\">%s</span><span class=\"flex-1\">- %s</span></div><div class=\"flex\"><span class=\"w-8 line-number text-right text-yellow-600 mr-2\">%s</span><span class=\"flex-1\">+ %s</span></div></div>\n",
                                oldLineNum, highlightWords(oldWords, newWords, true), newLineNum, highlightWords(oldWords, newWords, false)));
                        break;
                }
            }
        } else {
            diffHtmlContent.append("File content cannot be displayed as it is not a text file.");
        }

        String oldTimestamp = "N/A";
        String newTimestamp = "N/A";

        if (oldFile != null && Files.exists(oldFile)) {
            FileTime oldTime = Files.getLastModifiedTime(oldFile);
            oldTimestamp = LocalDateTime.ofInstant(Instant.ofEpochMilli(oldTime.toMillis()), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }

        if (newFile != null && Files.exists(newFile)) {
            FileTime newTime = Files.getLastModifiedTime(newFile);
            newTimestamp = LocalDateTime.ofInstant(Instant.ofEpochMilli(newTime.toMillis()), ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }

        String reportContent = String.format(DIFF_REPORT_TEMPLATE, diff.getFileName(), diff.getFileName(), oldFile, newFile, oldTimestamp, newTimestamp, diffHtmlContent.toString());
        Files.write(outputPath, reportContent.getBytes());

        return "diffs/" + outputPath.getFileName().toString();
    }

    public String generateSimpleReport(String relativePath, String changeType, Path outputDir, Path oldDir, Path newDir) throws IOException {
        Path diffsSubDir = outputDir.resolve("diffs");
        Files.createDirectories(diffsSubDir);

        String safeFilename = relativePath.replace('/', '_').replace('\\', '_');
        Path outputPath = diffsSubDir.resolve(changeType + "_" + safeFilename + ".html");

        String colorClass = "text-gray-600";
        String statusText = "Unchanged";
        String fileContent = "File content is not a readable text file or the file does not exist.";

        Path filePath = null;
        if ("added".equals(changeType)) {
            colorClass = "text-green-600";
            statusText = "Added";
            filePath = newDir.resolve(relativePath);
        } else if ("deleted".equals(changeType)) {
            colorClass = "text-red-600";
            statusText = "Deleted";
            filePath = oldDir.resolve(relativePath);
        } else if ("unchanged".equals(changeType)) {
            colorClass = "text-gray-600";
            statusText = "Unchanged";
            filePath = newDir.resolve(relativePath);
        }

        if (filePath != null && Files.exists(filePath) && isTextFile(filePath)) {
            fileContent = Files.lines(filePath, StandardCharsets.UTF_8).collect(Collectors.joining("\n"));
        }

        String reportContent = String.format(SIMPLE_REPORT_TEMPLATE, relativePath, relativePath, relativePath, colorClass, statusText, escapeHtml(fileContent));
        Files.write(outputPath, reportContent.getBytes());

        return "diffs/" + outputPath.getFileName().toString();
    }

    private boolean isTextFile(Path path) {
        if (path == null || !Files.exists(path)) {
            return false;
        }
        String fileName = path.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            String extension = fileName.substring(dotIndex + 1).toLowerCase();
            return TEXT_FILE_EXTENSIONS.contains(extension);
        }
        // Assume files without an extension are text files
        return true;
    }

    private String highlightWords(String[] oldWords, String[] newWords, boolean isOld) {
        StringBuilder result = new StringBuilder();
        Stream.of(isOld ? oldWords : newWords).forEach(word -> {
            boolean isChanged = !Stream.of(isOld ? newWords : oldWords).anyMatch(w -> w.equals(word));
            if (isChanged) {
                result.append(String.format("<span class=\"%s\">%s</span> ", isOld ? "diff-word-remove" : "diff-word-add", escapeHtml(word)));
            } else {
                result.append(escapeHtml(word)).append(" ");
            }
        });
        return result.toString().trim();
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#x27;");
    }
}