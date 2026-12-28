package ink.glowing.utils;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Case-insensitive unique key backed by a normalized string, safe to compare with {@code ==}.
 */
public final class Pointer {
    private static final Map<String, Pointer> POINTERS = new ConcurrentHashMap<>();

    private final @NotNull String key;

    private Pointer(@NotNull String key) {
        this.key = key;
    }

    /**
     * Returns the {@link Pointer} for {@code key}, ignoring case.
     * @param key the key
     * @return the pointer
     */
    public static @NotNull Pointer of(@NotNull String key) {
        return POINTERS.computeIfAbsent(
                key.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT).intern(),
                Pointer::new
        );
    }

    /**
     * Returns the normalized key of this pointer.
     * @return the key
     */
    @Contract(pure = true)
    public @NotNull String key() {
        return key;
    }

    @Override
    public @NotNull String toString() {
        return key;
    }
}
