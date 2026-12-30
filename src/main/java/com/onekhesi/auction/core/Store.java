package com.onekhesi.auction.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Small JSON persistence that never loses a file it could not read. */
public final class Store {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Store() {}

    public static <T> T load(Path file, Class<T> type, T fallback) {
        if (!Files.exists(file)) return fallback;
        try {
            T value = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), type);
            return value == null ? fallback : value;
        } catch (IOException | RuntimeException e) {
            try {
                Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
                // nothing more we can do
            }
            return fallback;
        }
    }

    public static void save(Path file, Object value) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(value), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("[1kHesi] Could not save " + file + ": " + e.getMessage());
        }
    }
}
