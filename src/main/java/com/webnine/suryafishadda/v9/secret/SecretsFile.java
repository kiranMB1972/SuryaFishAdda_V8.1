package com.webnine.suryafishadda.v9.secret;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Reads and changes %USERPROFILE%\SuryaFishAdda\secrets.properties line by line: other lines and comments stay exactly as they are. */
public final class SecretsFile {
    private final Path file;
    public SecretsFile(Path file) { this.file = file; }
    public static SecretsFile ofThisPc() { return new SecretsFile(SecretBox.folder().resolve("secrets.properties")); }

    public Map<String, String> all() {
        Properties p = new Properties();
        if (Files.exists(file)) try (var r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) { p.load(r); } catch (IOException e) { throw new IllegalStateException("cannot read " + file, e); }
        Map<String, String> m = new TreeMap<>();
        p.forEach((k, v) -> m.put(String.valueOf(k), String.valueOf(v)));
        return m;
    }

    public void put(Map<String, String> values) {
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = Files.exists(file) ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8)) : new ArrayList<>();
            lines.removeIf(l -> values.keySet().stream().anyMatch(k -> l.strip().matches("(?s)" + java.util.regex.Pattern.quote(k) + "\\s*[=:].*")));
            values.forEach((k, v) -> { if (v != null) lines.add(k + "=" + v.replace("\\", "\\\\")); });
            Path tmp = file.resolveSibling(file.getFileName() + ".new");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            SecretBox.onlyOwner(file);
        } catch (IOException e) { throw new IllegalStateException("cannot write " + file + ": " + e.getMessage(), e); }
    }
}
