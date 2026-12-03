package dev.rendercapture;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

final class Store {
    static final Gson JSON = new GsonBuilder().serializeNulls().setPrettyPrinting().create();

    static String safe(String input) {
        String s = input.strip().replaceAll("[^a-zA-Z0-9_-]+", "_");
        if (!s.matches(".*[A-Za-z0-9-].*")) throw new IllegalArgumentException("Use a name with letters, digits or a hyphen.");
        s = s.substring(0, Math.min(90, s.length()));
        return s.toUpperCase(Locale.ROOT).matches("CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]") ? "_" + s : s;
    }

    static Path directory(Path parent, String name) throws IOException {
        Path p = parent.resolve(name);
        try { Files.createDirectory(p); }
        catch (FileAlreadyExistsException e) {
            if (!Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Expected an output directory at " + p);
        }
        return p;
    }

    static Path reserve(Path world, String name) throws IOException {
        for (int i=1; ; i++) {
            Path p = world.resolve(i == 1 ? name : name + "_" + i);
            try { return Files.createDirectory(p); }
            catch (FileAlreadyExistsException duplicate) { /* Try the next suffix. */ }
        }
    }

    static List<String> list(Path world) throws IOException {
        try (var entries = Files.list(world)) {
            return entries.filter(p -> Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS))
                .filter(p -> Files.isRegularFile(p.resolve("reference.png")) && Files.isRegularFile(p.resolve("metadata.json")))
                .map(p -> p.getFileName().toString()).sorted().toList();
        }
    }

    interface ImageWriter { void write(Path path) throws IOException; }

    static Path write(Path world, String name, Metadata frame, ImageWriter png) throws IOException {
        Path dir = reserve(world, name);
        try {
            png.write(dir.resolve("reference.png"));
            Files.writeString(dir.resolve("metadata.tmp"), JSON.toJson(frame.named(dir.getFileName().toString())));
            Files.move(dir.resolve("metadata.tmp"), dir.resolve("metadata.json"));
            return dir;
        } catch (IOException | RuntimeException error) {
            try {
                Files.deleteIfExists(dir.resolve("metadata.tmp"));
                Files.deleteIfExists(dir.resolve("reference.png"));
                Files.delete(dir);
            } catch (IOException cleanup) { error.addSuppressed(cleanup); }
            throw error;
        }
    }
}
