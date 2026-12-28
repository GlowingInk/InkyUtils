package ink.glowing.utils.params;

import ink.glowing.utils.Convertable;
import ink.glowing.utils.Matchable;
import ink.glowing.utils.Pointer;
import ink.glowing.utils.bool.TriState;
import it.unimi.dsi.fastutil.ints.IntObjectBiConsumer;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.function.*;

/**
 * A {@link Parameter} view with map keys converted to {@link Pointer}s for
 * reference-identity lookups. Obtain one via {@link Parameter#toPointered()}.
 */
public final class PointeredParameter implements Parameterizable, Matchable<PointeredParameter>,
        Convertable.OfInt, Convertable.OfLong, Convertable.OfDouble,
        Convertable.OfTriState, Convertable.OfBoolean, Convertable.OfEnum {
    private static final PointeredParameter MISSING = new PointeredParameter(MissingValue.INSTANCE, null, null);
    private static final PointeredParameter EMPTY_MAP = new PointeredParameter(CompoundValues.OfMap.EMPTY, Reference2ObjectMaps.emptyMap(), null);
    private static final PointeredParameter EMPTY_LIST = new PointeredParameter(CompoundValues.OfList.EMPTY, null, new PointeredParameter[0]);
    private static final Set<Pointer> SINGLE_KEY = Set.of(Pointer.of("0"));

    private final @NotNull Parameter source;
    private final @Nullable Map<Pointer, PointeredParameter> map;
    private final @Nullable PointeredParameter[] list;
    private Set<Pointer> cachedKeys;

    private PointeredParameter(@NotNull Parameter source, @Nullable Map<Pointer, PointeredParameter> map, @Nullable PointeredParameter[] list) {
        this.source = source;
        this.map = map;
        this.list = list;
    }

    static @NotNull @Unmodifiable PointeredParameter of(@NotNull Parameter parameter) {
        return switch (parameter) {
            case MissingValue _ -> MISSING;
            case ValueBase value -> new PointeredParameter(value, null, null);
            case CompoundValues.OfMap map -> {
                if (map.internalValue.isEmpty()) yield map == CompoundValues.OfMap.EMPTY
                        ? EMPTY_MAP
                        : new PointeredParameter(map, Reference2ObjectMaps.emptyMap(), null);
                var copy = new Reference2ObjectLinkedOpenHashMap<Pointer, PointeredParameter>(map.internalValue.size());
                for (var entry : map.internalValue.entrySet()) {
                    copy.put(Pointer.of(entry.getKey()), of(entry.getValue()));
                }
                yield new PointeredParameter(map, copy, null);
            }
            case CompoundValues.OfList list -> {
                int size = list.internalValue.size();
                if (size == 0) yield list == CompoundValues.OfList.EMPTY
                        ? EMPTY_LIST
                        : new PointeredParameter(list, null, EMPTY_LIST.list);
                PointeredParameter[] copy = new PointeredParameter[size];
                for (int i = 0; i < size; i++) {
                    copy[i] = of(list.internalValue.get(i));
                }
                yield new PointeredParameter(list, null, copy);
            }
        };
    }

    /**
     * Returns the number of values held by this parameter.
     * @return the value count
     */
    @Contract(pure = true)
    public int count() {
        if (map != null) return map.size();
        if (list != null) return list.length;
        return source.count();
    }

    /**
     * Returns map keys in written order, list indexes, or {@code "0"} for a plain value.
     * @return the unmodifiable set of keys
     */
    @Contract(pure = true)
    public @NotNull @Unmodifiable Set<Pointer> keys() {
        if (map != null) return map.isEmpty() ? Set.of() : Collections.unmodifiableSet(map.keySet());
        if (isMissing()) return Set.of();
        if (isPlain()) return SINGLE_KEY;
        Set<Pointer> cached = cachedKeys;
        if (cached == null) {
            Set<Pointer> set = LinkedHashSet.newLinkedHashSet(list.length);
            for (int i = 0; i < list.length; i++) {
                set.add(Pointer.of(Integer.toString(i)));
            }
            cachedKeys = cached = Collections.unmodifiableSet(set);
        }
        return cached;
    }

    /**
     * Returns the raw string of the underlying {@link Parameter}.
     * @return the raw value
     */
    @Contract(pure = true)
    public @NotNull String raw() {
        return source.raw();
    }

    /**
     * Returns the unescaped text value of the underlying {@link Parameter}.
     * @return the text value
     */
    @Contract(pure = true)
    public @NotNull String textValue() {
        return source.textValue();
    }

    @Override
    @Contract(pure = true)
    public boolean matches(@NotNull PointeredParameter other) {
        return source.matches(other.source);
    }

    /**
     * Serializes the underlying {@link Parameter}.
     * @param topLevel whether to omit wrapping brackets/braces
     * @return the serialized form
     */
    @Contract(pure = true)
    public @NotNull String serialize(boolean topLevel) {
        return source.serialize(topLevel);
    }

    /**
     * Returns whether this is a list.
     * @return {@code true} if this is a list
     */
    @Contract(pure = true)
    public boolean isList() {
        return list != null;
    }

    /**
     * Returns whether this is a map.
     * @return {@code true} if this is a map
     */
    @Contract(pure = true)
    public boolean isMap() {
        return map != null;
    }

    /**
     * Returns whether this is a plain value.
     * @return {@code true} if this is a plain value
     */
    @Contract(pure = true)
    public boolean isPlain() {
        return source.isPlain();
    }

    /**
     * Returns whether this is the missing parameter.
     * @return {@code true} if missing
     */
    @Contract(pure = true)
    public boolean isMissing() {
        return source.isMissing();
    }

    @Override
    @Contract(pure = true)
    public @NotNull @Unmodifiable Parameter asParameter() {
        return source;
    }

    /**
     * Looks up a nested parameter by key (parsed as an index for lists and plain values).
     * @param key the key to look up
     * @return the nested parameter, or the missing one if absent
     */
    @Contract(pure = true)
    public @NotNull @Unmodifiable PointeredParameter get(@NotNull Pointer key) {
        if (map != null) return map.getOrDefault(key, MISSING);
        if (isMissing()) return this;
        int index = ParameterHelper.parseIndexKey(key.key());
        return index >= 0 ? get(index) : MISSING;
    }

    /**
     * Looks up a nested parameter by index (used as a key for maps).
     * @param index the index to look up
     * @return the nested parameter, or the missing one if absent
     */
    @Contract(pure = true)
    public @NotNull @Unmodifiable PointeredParameter get(int index) {
        if (list != null) {
            return index >= 0 && index < list.length ? list[index] : MISSING;
        }
        if (map != null) {
            return map.getOrDefault(Pointer.of(Integer.toString(index)), MISSING);
        }
        return isPlain() && index == 0 ? this : MISSING;
    }

    /**
     * Returns this parameter as an {@link Optional}.
     * @return this parameter, or empty if missing
     */
    @Contract(pure = true)
    public @NotNull Optional<PointeredParameter> toOptional() {
        return isMissing() ? Optional.empty() : Optional.of(this);
    }

    /**
     * Looks up a nested parameter by key.
     * @param key the key to look up
     * @return the nested parameter, or empty if missing
     */
    @Contract(pure = true)
    public @NotNull Optional<PointeredParameter> find(@NotNull Pointer key) {
        return get(key).toOptional();
    }

    /**
     * Looks up a nested parameter by index.
     * @param index the index to look up
     * @return the nested parameter, or empty if missing
     */
    @Contract(pure = true)
    public @NotNull Optional<PointeredParameter> find(int index) {
        return get(index).toOptional();
    }

    /**
     * Returns whether a nested parameter exists for the key.
     * @param key the key to look up
     * @return {@code true} if present
     */
    @Contract(pure = true)
    public boolean contains(@NotNull Pointer key) {
        return !get(key).isMissing();
    }

    /**
     * Returns whether a nested parameter exists at the index.
     * @param index the index to look up
     * @return {@code true} if present
     */
    @Contract(pure = true)
    public boolean contains(int index) {
        return !get(index).isMissing();
    }

    /**
     * Calls {@code action} for each key in {@link #keys()} and its value.
     * @param action the action to call
     */
    public void forKeyed(@NotNull BiConsumer<@NotNull Pointer, @NotNull PointeredParameter> action) {
        if (map != null) {
            for (var entry : map.entrySet()) action.accept(entry.getKey(), entry.getValue());
            return;
        }
        for (Pointer key : keys()) action.accept(key, get(key));
    }

    /**
     * Calls {@code action} for each index in {@code [0, count())} and its value.
     * @param action the action to call
     */
    public void forIndexed(@NotNull IntObjectBiConsumer<@NotNull PointeredParameter> action) {
        if (list != null) {
            for (int i = 0; i < list.length; i++) action.accept(i, list[i]);
            return;
        }
        for (int i = 0, count = count(); i < count; i++) action.accept(i, get(i));
    }

    /**
     * Looks up a nested parameter by key and returns its {@link #textValue()}.
     * @param key the key to look up
     * @return the text value, or empty if absent
     */
    @Contract(pure = true)
    public @NotNull String getText(@NotNull Pointer key) {
        return get(key).textValue();
    }

    /**
     * Looks up a nested parameter by index and returns its {@link #textValue()}.
     * @param index the index to look up
     * @return the text value, or empty if absent
     */
    @Contract(pure = true)
    public @NotNull String getText(int index) {
        return get(index).textValue();
    }

    /**
     * Maps this parameter's {@link #textValue()}.
     * @param <$Result> the result type
     * @param mapper the mapper
     * @return the mapped result
     */
    public <$Result> $Result as(@NotNull Function<@NotNull String, ? extends $Result> mapper) {
        return source.as(mapper);
    }

    @Override
    @Contract(pure = true)
    public @NotNull OptionalInt asInt() {
        return source.asInt();
    }

    @Override
    @Contract(pure = true)
    public int asInt(int fallback) {
        return source.asInt(fallback);
    }

    @Override
    public int asInt(@NotNull IntSupplier fallback) {
        return source.asInt(fallback);
    }

    @Override
    @Contract(pure = true)
    public @NotNull OptionalLong asLong() {
        return source.asLong();
    }

    @Override
    @Contract(pure = true)
    public long asLong(long fallback) {
        return source.asLong(fallback);
    }

    @Override
    public long asLong(@NotNull LongSupplier fallback) {
        return source.asLong(fallback);
    }

    @Override
    @Contract(pure = true)
    public @NotNull OptionalDouble asDouble() {
        return source.asDouble();
    }

    @Override
    @Contract(pure = true)
    public double asDouble(double fallback) {
        return source.asDouble(fallback);
    }

    @Override
    public double asDouble(@NotNull DoubleSupplier fallback) {
        return source.asDouble(fallback);
    }

    @Override
    @Contract(pure = true)
    public @NotNull TriState asTriState() {
        return source.asTriState();
    }

    @Override
    @Contract(pure = true)
    public boolean asBoolean() {
        return source.asBoolean();
    }

    @Override
    @Contract(pure = true)
    public boolean asBoolean(boolean fallback) {
        return source.asBoolean(fallback);
    }

    @Override
    public boolean asBoolean(@NotNull BooleanSupplier fallback) {
        return source.asBoolean(fallback);
    }

    @Override
    @Contract(pure = true)
    public <$Enum extends Enum<$Enum>> @NotNull Optional<$Enum> asEnum(@NotNull Class<$Enum> type) {
        return source.asEnum(type);
    }

    @Override
    @Contract(value = "_, !null -> !null", pure = true)
    public <$Enum extends Enum<$Enum>> @Nullable $Enum asEnum(@NotNull Class<$Enum> type, @Nullable $Enum fallback) {
        return source.asEnum(type, fallback);
    }

    @Override
    @Contract(pure = true)
    public <$Enum extends Enum<$Enum>> @NotNull $Enum asEnum(@NotNull $Enum fallback) {
        return source.asEnum(fallback);
    }

    @Override
    public boolean equals(Object obj) {
        return obj == this || obj instanceof PointeredParameter other && source.equals(other.source);
    }

    @Override
    public int hashCode() {
        return source.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return source.toString();
    }
}

