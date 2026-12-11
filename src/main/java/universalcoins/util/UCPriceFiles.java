package universalcoins.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraftforge.fml.common.Loader;

final class UCPriceFiles {
    private final Map<String, Path> sources = new HashMap<>();

    private static Path directory() {
        return Loader.instance().getConfigDir().toPath().resolve("universalcoins");
    }

    boolean exists() {
        return Files.isDirectory(directory());
    }

    Map<String, Integer> load() throws IOException {
        Map<String, Integer> prices = new HashMap<>();
        Map<String, Path> loadedSources = new HashMap<>();
        try (Stream<Path> files = Files.list(directory())) {
            for (Path file : files.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".csv"))
                    .sorted().collect(Collectors.toList())) {
                try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    read(reader, prices, loadedSources, file);
                }
            }
        }
        sources.clear();
        sources.putAll(loadedSources);
        return prices;
    }

    void applyDefaults(Map<String, Integer> prices) throws IOException {
        Map<String, Integer> defaults = new HashMap<>();
        try (InputStream stream = UCPriceFiles.class.getResourceAsStream("pricelists/minecraft.csv")) {
            if (stream == null) {
                throw new IOException("Missing bundled price list");
            }
            read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)), defaults,
                    new HashMap<>(), null);
        }
        defaults.forEach(prices::replace);
    }

    private static void read(BufferedReader reader, Map<String, Integer> prices, Map<String, Path> sources,
            Path file) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            String key = entryKey(line);
            if (key == null) {
                continue;
            }
            try {
                int value = Integer.parseInt(line.substring(line.indexOf('=') + 1).trim());
                prices.put(key, value);
                if (file != null) {
                    sources.put(key, file);
                }
            } catch (NumberFormatException ignored) {
                // Leave malformed entries in the file for the administrator to correct.
            }
        }
    }

    void save(Map<String, Integer> prices) throws IOException {
        Path folder = directory();
        Files.createDirectories(folder);
        Map<Path, Map<String, Integer>> files = new TreeMap<>();
        prices.forEach((key, price) -> {
            int colon = key.indexOf(':');
            String namespace = colon < 0 ? "oredictionary" : key.substring(0, colon);
            if (!namespace.matches("[a-z0-9_.-]+")) {
                return;
            }
            Path file = sources.getOrDefault(key, folder.resolve(namespace + ".csv"));
            files.computeIfAbsent(file, ignored -> new TreeMap<>(Comparator.reverseOrder())).put(key, price);
        });
        for (Map.Entry<Path, Map<String, Integer>> file : files.entrySet()) {
            write(file.getKey(), file.getValue());
        }
    }

    private static void write(Path file, Map<String, Integer> prices) throws IOException {
        Path temp = Files.createTempFile(file.getParent(), "prices-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                Set<String> written = new HashSet<>();
                if (Files.isRegularFile(file)) {
                    try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            String key = entryKey(line);
                            Integer price = key == null ? null : prices.get(key);
                            if (price != null) {
                                written.add(key);
                            }
                            writer.write(price == null ? line : key + "=" + price);
                            writer.newLine();
                        }
                    }
                }
                for (Map.Entry<String, Integer> entry : prices.entrySet()) {
                    if (!written.contains(entry.getKey())) {
                        writer.write(entry.getKey() + "=" + entry.getValue());
                        writer.newLine();
                    }
                }
            }
            try {
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static String entryKey(String line) {
        String text = line.trim();
        int separator = text.indexOf('=');
        return separator <= 0 || text.startsWith("#") || text.startsWith("//")
                ? null : text.substring(0, separator).trim();
    }
}
