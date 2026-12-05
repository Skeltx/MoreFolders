package ru.xmeowwwly.morefolders.locator;

import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.fml.loading.moddiscovery.AbstractJarFileModLocator;
import net.minecraftforge.forgespi.locating.IModLocator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Loads mod jars from nested folders, with a config file and glob exclusions.
 */
public class MoreFoldersLocator extends AbstractJarFileModLocator {
    private static final String CONFIG_FILE = "morefolders.toml";
    private static final int DEFAULT_DEPTH = 16;

    private boolean configLoaded;
    private Path modsRoot;
    private Path dlcsRoot;
    private int maxDepth = DEFAULT_DEPTH;
    private final List<Pattern> excludePatterns = new ArrayList<>();

    @Override
    public List<ModFileOrException> scanMods() {
        List<ModFileOrException> modFiles = new ArrayList<>();
        try (Stream<Path> candidates = scanCandidates()) {
            candidates.forEach(path -> {
                try {
                    modFiles.add(createMod(path));
                } catch (Exception e) {
                    System.err.println("[MoreFolders] Failed to load " + path + ": " + e.getMessage());
                }
            });
        }
        return modFiles;
    }

    @Override
    public Stream<Path> scanCandidates() {
        loadConfig();
        return Stream.concat(scanModsRoot(), scanDlcMods()).distinct().sorted();
    }

    private Stream<Path> scanModsRoot() {
        if (modsRoot == null || !Files.isDirectory(modsRoot)) {
            return Stream.empty();
        }
        try {
            return Files.walk(modsRoot, maxDepth)
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getNameCount() > modsRoot.getNameCount() + 1)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .filter(path -> !isExcluded(path))
                    .sorted();
        } catch (IOException | UncheckedIOException e) {
            System.err.println("[MoreFolders] Unable to scan " + modsRoot + ": " + e.getMessage());
            return Stream.empty();
        }
    }

    private Stream<Path> scanDlcMods() {
        if (dlcsRoot == null || !Files.isDirectory(dlcsRoot)) {
            return Stream.empty();
        }
        try {
            return Files.walk(dlcsRoot, maxDepth)
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getNameCount() > dlcsRoot.getNameCount() + 1)
                    .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .filter(this::isDlcModPath)
                    .filter(path -> !isExcluded(path))
                    .sorted();
        } catch (IOException | UncheckedIOException e) {
            System.err.println("[MoreFolders] Unable to scan " + dlcsRoot + ": " + e.getMessage());
            return Stream.empty();
        }
    }

    private boolean isDlcModPath(Path path) {
        Path relative = dlcsRoot.relativize(path);
        if (relative.getNameCount() < 2) {
            return false;
        }
        String dlcName = relative.getName(0).toString();
        if (dlcName.equalsIgnoreCase("DLC_Off") || dlcName.equalsIgnoreCase("DLCoff")) {
            return false;
        }
        for (int i = 1; i < relative.getNameCount() - 1; i++) {
            if (relative.getName(i).toString().equalsIgnoreCase("resourcepacks")) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String name() {
        return "morefolders_locator";
    }

    @Override
    public void initArguments(java.util.Map<String, ?> arguments) {
        // Config is read on first scan.
    }

    private void loadConfig() {
        if (configLoaded) {
            return;
        }
        configLoaded = true;
        Path gameDir = FMLPaths.GAMEDIR.get();
        Path configFile = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
        String modsPath = "mods";
        String dlcsPath = "DLCs";
        List<String> excludes = new ArrayList<>();
        excludes.add("**/Off mods/**");
        excludes.add("**/Off DLCs mods/**");

        try {
            if (!Files.exists(configFile)) {
                Files.createDirectories(configFile.getParent());
                Files.write(configFile, defaultConfig().getBytes(StandardCharsets.UTF_8));
                System.out.println("[MoreFolders] Created default config: " + configFile);
            }
            for (String raw : Files.readAllLines(configFile, StandardCharsets.UTF_8)) {
                String line = stripComment(raw).trim();
                if (line.isEmpty() || line.startsWith("[") || !line.contains("=")) {
                    continue;
                }
                String key = line.substring(0, line.indexOf('=')).trim();
                String value = line.substring(line.indexOf('=') + 1).trim();
                switch (key) {
                    case "modsPath" -> modsPath = unquote(value);
                    case "dlcsPath" -> dlcsPath = unquote(value);
                    case "maxDepth" -> {
                        try {
                            maxDepth = Math.max(1, Math.min(256, Integer.parseInt(unquote(value))));
                        } catch (NumberFormatException ignored) {
                            maxDepth = DEFAULT_DEPTH;
                        }
                    }
                    case "exclude" -> excludes = parseArray(value);
                    default -> {
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[MoreFolders] Unable to read config " + configFile + ": " + e.getMessage());
        }

        Path configured = Path.of(modsPath);
        modsRoot = configured.isAbsolute() ? configured.normalize() : gameDir.resolve(configured).normalize();
        Path configuredDlcs = Path.of(dlcsPath);
        dlcsRoot = configuredDlcs.isAbsolute() ? configuredDlcs.normalize() : gameDir.resolve(configuredDlcs).normalize();
        excludePatterns.clear();
        for (String glob : excludes) {
            String cleaned = glob.trim();
            if (!cleaned.isEmpty()) {
                excludePatterns.add(Pattern.compile(globToRegex(cleaned)));
            }
        }
        System.out.println("[MoreFolders] Scanning " + modsRoot + " and " + dlcsRoot
                + " (depth " + maxDepth + ", excludes " + excludePatterns.size() + ")");
    }

    private boolean isExcluded(Path path) {
        if (excludePatterns.isEmpty()) {
            return false;
        }
        Path gameDir = FMLPaths.GAMEDIR.get();
        String relative;
        try {
            relative = gameDir.relativize(path).toString();
        } catch (IllegalArgumentException e) {
            relative = path.toString();
        }
        String normalized = relative.replace('\\', '/');
        String fileName = path.getFileName().toString();
        for (Pattern pattern : excludePatterns) {
            if (pattern.matcher(normalized).matches() || pattern.matcher(fileName).matches()) {
                return true;
            }
        }
        return false;
    }

    private static String defaultConfig() {
        return """
                # MoreFolders configuration
                # modsPath: folder to scan. Relative to the game directory, or an absolute path.
                # maxDepth: how many folder levels to scan (default 16).
                # exclude: glob patterns; matched against the game-relative path and the file name.
                # Off mods/Off DLCs are excluded by default; remove those lines to load them.

                modsPath = "mods"
                dlcsPath = "DLCs"
                maxDepth = 16
                exclude = ["**/Off mods/**", "**/Off DLCs mods/**"]
                """;
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if ((c == '"' || c == '\'') && (i == 0 || line.charAt(i - 1) != '\\')) {
                if (!quoted) {
                    quoted = true;
                    quote = c;
                } else if (quote == c) {
                    quoted = false;
                }
            } else if (c == '#' && !quoted) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String unquote(String value) {
        String trimmed = value.trim();
        if (trimmed.length() >= 2) {
            char first = trimmed.charAt(0);
            char last = trimmed.charAt(trimmed.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
                return trimmed.substring(1, trimmed.length() - 1);
            }
        }
        return trimmed;
    }

    private static List<String> parseArray(String value) {
        String trimmed = value.trim();
        if (trimmed.startsWith("[")) {
            int end = trimmed.lastIndexOf(']');
            if (end >= 0) {
                trimmed = trimmed.substring(1, end);
            }
        }
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        char quote = 0;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if ((c == '"' || c == '\'') && (i == 0 || trimmed.charAt(i - 1) != '\\')) {
                if (!quoted) {
                    quoted = true;
                    quote = c;
                    continue;
                } else if (quote == c) {
                    quoted = false;
                    continue;
                }
            }
            if (c == ',' && !quoted) {
                String item = current.toString().trim();
                if (!item.isEmpty()) {
                    result.add(item);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        String last = current.toString().trim();
        if (!last.isEmpty()) {
            result.add(last);
        }
        return result;
    }

    private static String globToRegex(String glob) {
        String normalized = glob.replace('\\', '/');
        StringBuilder regex = new StringBuilder("^");
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c == '*') {
                if (i + 1 < normalized.length() && normalized.charAt(i + 1) == '*') {
                    regex.append(".*");
                    i++;
                } else {
                    regex.append("[^/]*");
                }
            } else if (c == '?') {
                regex.append("[^/]");
            } else if ("\\.[]{}()+-^$|".indexOf(c) >= 0) {
                regex.append('\\').append(c);
            } else {
                regex.append(c);
            }
        }
        return regex.append('$').toString();
    }
}
