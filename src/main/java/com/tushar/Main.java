package com.tushar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        System.out.println("Starting Folder Comparison Tool");

        // The input file is hardcoded for simplicity. You can add logic to
        // read a file specified via command line arguments if needed.
        Path configFile = Paths.get("input.txt");
        System.out.println("Reading configuration from: " + configFile);

        Map<String, String> config = readConfig(configFile);
        if (config == null || !config.containsKey("servers") || !config.containsKey("appname")) {
            System.err.println("'servers' and 'appname' must be defined in the configuration file.");
            return;
        }

        String appName = config.get("appname");
        String servers = config.get("servers");
        String baseOldDir = config.getOrDefault("BASE_OLD_DIR", "").trim();
        String baseNewDir = config.getOrDefault("BASE_NEW_DIR", "").trim();

        // Remove leading/trailing slashes for clean path concatenation
        if (baseOldDir.startsWith("/") || baseOldDir.startsWith("\\")) baseOldDir = baseOldDir.substring(1);
        if (baseOldDir.endsWith("/") || baseOldDir.endsWith("\\")) baseOldDir = baseOldDir.substring(0, baseOldDir.length() - 1);
        if (baseNewDir.startsWith("/") || baseNewDir.startsWith("\\")) baseNewDir = baseNewDir.substring(1);
        if (baseNewDir.endsWith("/") || baseNewDir.endsWith("\\")) baseNewDir = baseNewDir.substring(0, baseNewDir.length() - 1);


        System.out.println("Application: " + appName);
        System.out.println("Base old directory: " + baseOldDir);
        System.out.println("Base new directory: " + baseNewDir);

        Path reportsDir = Paths.get("reports", appName);
        try {
            Files.createDirectories(reportsDir);
            System.out.println("Created output directory: " + reportsDir.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Error creating output directory: " + e.getMessage());
            return;
        }

        String[] serverList = servers.split(",");
        FileComparer comparer = new FileComparer();
        ReportGenerator generator = new ReportGenerator();

        for (String server : serverList) {
            server = server.trim();
            System.out.println("\n--- Processing server: " + server + " ---");

            // Constructing UNC paths dynamically with all backslashes
            String oldPathString = String.format("\\\\%s\\d$\\%s\\%s", server, baseOldDir.replace("/", "\\"), appName);
            String newPathString = String.format("\\\\%s\\d$\\%s\\%s", server, baseNewDir.replace("/", "\\"), appName);

            Path oldDir = Paths.get(oldPathString);
            Path newDir = Paths.get(newPathString);

            System.out.println("New folder path: " + newDir);
            System.out.println("Old folder path: " + oldDir);

            if (!Files.exists(newDir)) {
                System.out.println("New directory not found for '" + server + "' at '" + newDir + "'. Skipping.");
                continue;
            }
            if (!Files.exists(oldDir)) {
                System.out.println("Old directory not found for '" + server + "' at '" + oldDir + "'. Skipping.");
                continue;
            }

            try {
                // Change the map type to `Object` to be compatible with the new FileComparer
                Map<String, Object> comparisonResult = comparer.compareDirectories(newDir, oldDir);
                List<String> added = (List<String>) comparisonResult.get("added");
                List<String> deleted = (List<String>) comparisonResult.get("deleted");
                List<String> modified = (List<String>) comparisonResult.get("modified");
                System.out.println("Comparison completed. Found " + (added.size() + deleted.size() + modified.size()) + " changes.");

                Path reportHtmlPath = reportsDir.resolve(server + ".html");
                generator.generateReport(reportHtmlPath, comparisonResult, appName, newDir, oldDir);
                System.out.println("Report saved to: " + reportHtmlPath.toAbsolutePath());

            } catch (IOException e) {
                System.err.println("Error during comparison or report generation: " + e.getMessage());
            }
        }
        System.out.println("Script completed successfully.");
    }

    private static Map<String, String> readConfig(Path filePath) {
        Map<String, String> config = new HashMap<>();
        try {
            List<String> lines = Files.readAllLines(filePath);
            for (String line : lines) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    int equalsIndex = line.indexOf("=");
                    if (equalsIndex > 0) {
                        String key = line.substring(0, equalsIndex).trim();
                        String value = line.substring(equalsIndex + 1).trim();
                        config.put(key, value);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Error reading configuration file: " + e.getMessage());
            return null;
        }
        return config;
    }
}