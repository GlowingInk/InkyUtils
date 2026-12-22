package ink.glowing.utils.params.adapter;

import ink.glowing.utils.bool.BooleanUtils;
import ink.glowing.utils.hash.CaseInsensitive;
import ink.glowing.utils.params.Parameter;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * Converts arbitrary Java structures ({@link Map}, {@link Iterable}, arrays, scalars)
 * into {@link Parameter}.
 */
public interface ParameterAdapter {
    /**
     * The standard adapter that converts Java structures directly without unwrapping.
     */
    ParameterAdapter STANDARD = ParameterAdapterImpl.STANDARD;

    /**
     * Adapts an arbitrary value into a {@link Parameter}.
     * {@code null} becomes {@link Parameter#missing()}.
     * @param value the value to adapt
     * @return the adapted parameter
     */
    @NotNull Parameter adapt(@Nullable Object value);

    /**
     * Adapts a map into a map {@link Parameter}.
     * Entries with {@code null} keys or values that adapt to {@link Parameter#missing()} are skipped.
     * @param map the map to adapt
     * @return the adapted map parameter
     */
    default @NotNull Parameter adaptMap(@NotNull Map<?, ?> map) {
        return adaptMap(map, BooleanUtils.always(false));
    }

    /**
     * Adapts a map into a map {@link Parameter}, skipping any entry whose key equals {@code ignoredKey}
     * ignoring case.
     * @param map the map to adapt
     * @param ignoredKey the key to skip
     * @return the adapted map parameter
     */
    default @NotNull Parameter adaptMap(@NotNull Map<?, ?> map, @NotNull String ignoredKey) {
        return adaptMap(map, ignoredKey::equalsIgnoreCase);
    }

    /**
     * Adapts a map into a map {@link Parameter}, skipping any entry whose key matches {@code ignoredKeys}
     * ignoring case.
     * @param map the map to adapt
     * @param ignoredKeys the keys to skip
     * @return the adapted map parameter
     */
    default @NotNull Parameter adaptMap(@NotNull Map<?, ?> map, @NotNull String @NotNull ... ignoredKeys) {
        return adaptMap(map, Arrays.asList(ignoredKeys));
    }

    /**
     * Adapts a map into a map {@link Parameter}, skipping any entry whose key matches {@code ignoredKeys}
     * ignoring case.
     * @param map the map to adapt
     * @param ignoredKeys the keys to skip
     * @return the adapted map parameter
     */
    default @NotNull Parameter adaptMap(@NotNull Map<?, ?> map, @NotNull Collection<String> ignoredKeys) {
        if (ignoredKeys.isEmpty()) return adaptMap(map);
        if (ignoredKeys.size() == 1) return adaptMap(map, ignoredKeys.iterator().next());
        return adaptMap(map, CaseInsensitive.newSet(ignoredKeys)::contains);
    }

    /**
     * Adapts a map into a map {@link Parameter}, skipping any entry whose key matches {@code ignoredKeys}.
     * Entries with {@code null} keys or values that adapt to {@link Parameter#missing()} are also skipped.
     * @param map the map to adapt
     * @param ignoredKeys the predicate testing keys to skip
     * @return the adapted map parameter
     */
    @NotNull Parameter adaptMap(@NotNull Map<?, ?> map, @NotNull Predicate<@NotNull String> ignoredKeys);

    /**
     * Adapts an iterable into a list {@link Parameter}.
     * Elements that adapt to {@link Parameter#missing()} are skipped.
     * @param values the values to adapt
     * @return the adapted list parameter
     */
    @NotNull Parameter adaptList(@NotNull Iterable<?> values);

    /**
     * Creates an adapter that applies {@code unwrapper} to every encountered value before converting it,
     * allowing platform configuration nodes to unwrap into maps, iterables, or scalars recursively.
     * @param unwrapper the function applied to each value before adaptation
     * @return the unwrapping adapter
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull ParameterAdapter ofUnwrapping(@NotNull UnaryOperator<@Nullable Object> unwrapper) {
        return new ParameterAdapterImpl(unwrapper);
    }
}
