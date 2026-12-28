package ink.glowing.utils.params;

import ink.glowing.utils.Convertable;
import ink.glowing.utils.EnumUtils;
import ink.glowing.utils.Matchable;
import ink.glowing.utils.Pointer;
import ink.glowing.utils.bool.BooleanUtils;
import ink.glowing.utils.bool.TriState;
import ink.glowing.utils.hash.CaseInsensitive;
import ink.glowing.utils.num.NumberUtils;
import ink.glowing.utils.params.ParameterEditorImpl.NoopEditor;
import it.unimi.dsi.fastutil.ints.IntObjectBiConsumer;
import it.unimi.dsi.fastutil.ints.IntObjectPair;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.math.BigInteger;
import java.util.*;
import java.util.function.*;

import static ink.glowing.utils.params.ParameterHelper.isAbsent;

/**
 * A parsed parameter value: a plain string, a list ({@link #isList()}), or a map ({@link #isMap()}).
 * <p>
 * Lookups never return {@code null}; absent entries return {@link #missing()}, which chains safely.
 * Values are whitespace-separated; quote values with whitespace, colons or brackets, and escape
 * {@code \} and {@code '}. Lists use {@code [...]}, maps use {@code {...}} (omitted at the top level).
 * Nesting is limited to {@link #MAX_DEPTH}.
 */
public sealed interface Parameter extends Parameterizable, Matchable<Parameter>,
        Convertable.OfInt, Convertable.OfLong, Convertable.OfDouble,
        Convertable.OfTriState, Convertable.OfBoolean, Convertable.OfEnum
        permits MissingValue, ValueBase, CompoundValues {
    /**
     * System property overriding {@link #MAX_DEPTH}.
     */
    String MAX_DEPTH_PROPERTY = "ink.glowing.utils.params.maxDepth";

    /**
     * Maximum nesting depth ({@code 512} by default, clamped to {@code >=1}, read once at init).
     */
    int MAX_DEPTH = Math.max(1, Integer.getInteger(MAX_DEPTH_PROPERTY, 512));

    /**
     * Number of values held (always {@code 1} for a plain value).
     * @return the value count
     */
    @Contract(pure = true)
    int count();

    /**
     * Map keys in written order, list indexes, or {@code "0"} for a plain value.
     * @return the unmodifiable set of keys
     */
    @Contract(pure = true)
    @NotNull @Unmodifiable Set<String> keys();

    /**
     * Exact source text (quotes, escapes, wrapping brackets/braces). For factory-built parameters,
     * equals {@code serialize(true)}, except empty plain values which have an empty raw string.
     * @return the raw value
     */
    @Contract(pure = true)
    @NotNull String raw();

    /**
     * {@link #raw()} without escaping backslashes, and without quotes on plain values.
     * @return the unescaped value
     */
    @Contract(pure = true)
    @NotNull String textValue();

    /**
     * Compares held values ignoring quotes, escapes, spacing, map entry order and key case.
     * Plain values match exactly and list order matters.
     * @param other the parameter to compare with
     * @return {@code true} if both hold the same values
     */
    @Override
    @Contract(pure = true)
    boolean matches(@NotNull Parameter other);

    /**
     * Serializes to a normalized string that parses back identically.
     * @param topLevel whether to omit outer brackets/braces
     * @return the serialized form
     */
    @Contract(pure = true)
    @NotNull String serialize(boolean topLevel);

    /**
     * Returns whether this is a list ({@code [v1 v2]}, zero-based index lookup).
     * @return {@code true} if this is a list
     */
    @Contract(pure = true)
    default boolean isList() {
        return false;
    }

    /**
     * Returns whether this is a map ({@code {k1:v1 k2:v2}}). Keys are case-insensitive and keep written
     * order; repeated keys keep the first spelling and last value.
     * @return {@code true} if this is a map
     */
    @Contract(pure = true)
    default boolean isMap() {
        return false;
    }

    /**
     * Returns whether this is a plain value (neither list, map, nor {@link #missing()}).
     * @return {@code true} if this is a plain value
     */
    @Contract(pure = true)
    default boolean isPlain() {
        return false;
    }

    /**
     * Returns whether this is {@link #missing()}.
     * @return {@code true} if missing
     */
    @Contract(pure = true)
    default boolean isMissing() {
        return false;
    }

    @Override
    @Contract(value = "-> this", pure = true)
    default @NotNull @Unmodifiable Parameter asParameter() {
        return this;
    }

    /**
     * Absent-value sentinel returned by failed lookups. Holds no values, has empty text, chains
     * lookups to itself, and is skipped by {@code ofList(...)} / {@code ofMap(...)}.
     * @return the missing parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter missing() {
        return MissingValue.INSTANCE;
    }

    /**
     * Looks up a nested parameter by key (parsed as an index for lists and plain values).
     * @param key the key to look up
     * @return the nested parameter, or {@link #missing()}
     */
    @Contract(pure = true)
    @NotNull @Unmodifiable Parameter get(@NotNull String key);

    /**
     * Looks up a nested parameter by index (used as a key for maps).
     * @param index the index to look up
     * @return the nested parameter, or {@link #missing()}
     */
    @Contract(pure = true)
    @NotNull @Unmodifiable Parameter get(int index);

    /**
     * Follows {@code path} from this parameter.
     * @param path the path to follow
     * @return the nested parameter, or {@link #missing()} if any step is absent
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter get(@NotNull Path path) {
        return path.traverse(this);
    }

    /**
     * Returns a view of this parameter with map keys converted to {@link Pointer}s.
     * @return the pointer-keyed view
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable PointeredParameter toPointered() {
        return PointeredParameter.of(this);
    }

    /**
     * Returns this parameter as an {@link Optional}.
     * @return this parameter, or empty if {@link #missing()}
     */
    @Contract(pure = true)
    default @NotNull Optional<Parameter> toOptional() {
        return isMissing() ? Optional.empty() : Optional.of(this);
    }

    /**
     * Looks up by key.
     * @param key the key to look up
     * @return the nested parameter, or empty if {@link #missing()}
     */
    @Contract(pure = true)
    default @NotNull Optional<Parameter> find(@NotNull String key) {
        return get(key).toOptional();
    }

    /**
     * Looks up by index.
     * @param index the index to look up
     * @return the nested parameter, or empty if {@link #missing()}
     */
    @Contract(pure = true)
    default @NotNull Optional<Parameter> find(int index) {
        return get(index).toOptional();
    }

    /**
     * Looks up by path.
     * @param path the path to follow
     * @return the nested parameter, or empty if {@link #missing()}
     */
    @Contract(pure = true)
    default @NotNull Optional<Parameter> find(@NotNull Path path) {
        return get(path).toOptional();
    }

    /**
     * Returns whether {@link #get(String)} finds a non-missing parameter.
     * @param key the key to look up
     * @return {@code true} if present
     */
    @Contract(pure = true)
    default boolean contains(@NotNull String key) {
        return !get(key).isMissing();
    }

    /**
     * Returns whether {@link #get(int)} finds a non-missing parameter.
     * @param index the index to look up
     * @return {@code true} if present
     */
    @Contract(pure = true)
    default boolean contains(int index) {
        return !get(index).isMissing();
    }

    /**
     * Copy of this map with {@code key} set (case-insensitive, keeping existing spelling and order).
     * Non-maps return {@code this}.
     * @param key the key to set
     * @param value the value, absent ({@code null} or {@link #missing()}) removes the key
     * @return the resulting map, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter with(@NotNull String key, @Nullable Parameter value) {
        return this;
    }

    /**
     * Copy of this map with {@code entries} applied as by {@link #with(String, Parameter)}.
     * Non-maps return {@code this}.
     * @param entries the entries, {@code null} keys are skipped
     * @return the resulting map, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter with(@NotNull Map<String, Parameter> entries) {
        return this;
    }

    /**
     * Copy of this list with {@code index} set. Past-end non-absent writes fill gaps with
     * {@link #missing()} (memory grows with {@code index}); non-lists return {@code this}.
     * @param index the zero-based index, negative is ignored
     * @param value the value, absent blanks an existing entry
     * @return the resulting list, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter with(int index, @Nullable Parameter value) {
        return this;
    }

    /**
     * Copy of this list with {@code pairs} set as by {@link #with(int, Parameter)}.
     * Non-lists return {@code this}.
     * @param pairs the index/value pairs, {@code null} pairs and negative indexes are skipped
     * @return the resulting list, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter with(@NotNull Collection<? extends IntObjectPair<Parameter>> pairs) {
        return this;
    }

    /**
     * Copy of this list with {@code value} inserted at {@code index}, shifting later entries.
     * Past-end inserts fill gaps with {@link #missing()} (memory grows with {@code index}); non-lists return {@code this}.
     * @param index the zero-based index, negative is ignored
     * @param value the value, absent is ignored
     * @return the resulting list, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter withInsert(int index, @Nullable Parameter value) {
        return this;
    }

    /**
     * Copy of this list with each value inserted at its original index as by {@link #withInsert(int, Parameter)}.
     * Same-index inserts keep order; non-lists return {@code this}.
     * @param pairs the index/value pairs, {@code null} pairs, negative indexes and absent values are skipped
     * @return the resulting list, or {@code this} if unchanged
     */
    @Contract(pure = true)
    default @NotNull @Unmodifiable Parameter withInsert(@NotNull Collection<? extends IntObjectPair<Parameter>> pairs) {
        return this;
    }

    /**
     * Starts a chain of list edits (non-lists get a no-op editor).
     * @return the list editor
     */
    @Contract(pure = true)
    default @NotNull ParameterEditor.OfList editList() {
        return new NoopEditor(this);
    }

    /**
     * Starts a chain of map edits (non-maps get a no-op editor).
     * @return the map editor
     */
    @Contract(pure = true)
    default @NotNull ParameterEditor.OfMap editMap() {
        return new NoopEditor(this);
    }

    /**
     * Calls {@code action} with each key in {@link #keys()} and its value.
     * @param action the action to call
     */
    default void forKeyed(@NotNull BiConsumer<@NotNull String, @NotNull Parameter> action) {
        for (String key : keys()) action.accept(key, get(key));
    }

    /**
     * Calls {@code action} with each index in {@code [0, count())} and its value.
     * @param action the action to call
     */
    default void forIndexed(@NotNull IntObjectBiConsumer<@NotNull Parameter> action) {
        for (int i = 0, count = count(); i < count; i++) action.accept(i, get(i));
    }

    /**
     * Looks up a nested parameter by key and returns its {@link #textValue()}.
     * @param key the key to look up
     * @return the text value, or empty if absent
     */
    @Contract(pure = true)
    default @NotNull String getText(@NotNull String key) {
        return get(key).textValue();
    }

    /**
     * Looks up a nested parameter by index and returns its {@link #textValue()}.
     * @param index the index to look up
     * @return the text value, or empty if absent
     */
    @Contract(pure = true)
    default @NotNull String getText(int index) {
        return get(index).textValue();
    }

    /**
     * Looks up a nested parameter by path and returns its {@link #textValue()}.
     * @param path the path to follow
     * @return the text value, or empty if absent
     */
    @Contract(pure = true)
    default @NotNull String getText(@NotNull Path path) {
        return get(path).textValue();
    }

    /**
     * Maps this parameter's {@link #textValue()}.
     * @param <$Result> the result type
     * @param mapper the mapper, receiving an empty string for {@link #missing()}
     * @return the mapped result
     */
    default <$Result> $Result as(@NotNull Function<@NotNull String, ? extends $Result> mapper) {
        return mapper.apply(textValue());
    }

    @Override
    @Contract(pure = true)
    default @NotNull OptionalInt asInt() {
        return NumberUtils.parseInt(textValue());
    }

    @Override
    @Contract(pure = true)
    default int asInt(int fallback) {
        return NumberUtils.parseInt(textValue(), fallback);
    }

    @Override
    default int asInt(@NotNull IntSupplier fallback) {
        return NumberUtils.parseInt(textValue(), fallback);
    }

    @Override
    @Contract(pure = true)
    default @NotNull OptionalLong asLong() {
        return NumberUtils.parseLong(textValue());
    }

    @Override
    @Contract(pure = true)
    default long asLong(long fallback) {
        return NumberUtils.parseLong(textValue(), fallback);
    }

    @Override
    default long asLong(@NotNull LongSupplier fallback) {
        return NumberUtils.parseLong(textValue(), fallback);
    }

    @Override
    @Contract(pure = true)
    default @NotNull OptionalDouble asDouble() {
        return NumberUtils.parseDouble(textValue());
    }

    @Override
    @Contract(pure = true)
    default double asDouble(double fallback) {
        return NumberUtils.parseDouble(textValue(), fallback);
    }

    @Override
    default double asDouble(@NotNull DoubleSupplier fallback) {
        return NumberUtils.parseDouble(textValue(), fallback);
    }

    @Override
    @Contract(pure = true)
    default @NotNull TriState asTriState() {
        return TriState.parseNatural(textValue());
    }

    @Override
    @Contract(pure = true)
    default boolean asBoolean(boolean fallback) {
        return BooleanUtils.parseBoolean(textValue(), fallback);
    }

    @Override
    default boolean asBoolean(@NotNull BooleanSupplier fallback) {
        return BooleanUtils.parseBoolean(textValue(), fallback);
    }

    @Override
    @Contract(value = "_, !null -> !null", pure = true)
    default <$Enum extends Enum<$Enum>> @Nullable $Enum asEnum(@NotNull Class<$Enum> type, @Nullable $Enum fallback) {
        return EnumUtils.parseEnum(textValue(), type, fallback);
    }

    /**
     * Returns an empty plain value parameter.
     * @return the empty parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue() {
        return StringValue.EMPTY;
    }

    /**
     * Returns a plain value of the given string.
     * @param value the string, {@code null} becomes empty
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(@Nullable String value) {
        return value == null || value.isEmpty()
                ? StringValue.EMPTY
                : new StringValue(value);
    }

    /**
     * Returns a typed {@code int} plain value.
     * @param value the number
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(int value) {
        return new NumberValues.OfInt(value);
    }

    /**
     * Returns a typed {@code long} plain value.
     * @param value the number
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(long value) {
        return new NumberValues.OfLong(value);
    }

    /**
     * Returns a typed {@code double} plain value.
     * @param value the number
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(double value) {
        return new NumberValues.OfDouble(value);
    }

    /**
     * Returns a plain value of the given number. Standard boxed primitives and {@code BigInteger}
     * fitting in {@code long} are stored in typed form; others use {@code toString()}.
     * @param value the number, {@code null} becomes empty
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(@Nullable Number value) {
        return switch (value) {
            case null -> StringValue.EMPTY;
            case Byte _, Short _, Integer _ -> new NumberValues.OfInt(value.intValue());
            case Long _ -> new NumberValues.OfLong(value.longValue());
            case Float _, Double _ -> new NumberValues.OfDouble(value.doubleValue());
            case BigInteger num -> {
                int bits = num.bitLength();
                if (bits <= 31) yield new NumberValues.OfInt(num.intValue());
                if (bits <= 63) yield new NumberValues.OfLong(num.longValue());
                yield ofValue(num.toString());
            }
            default -> ofValue(value.toString());
        };
    }

    /**
     * Returns a typed {@code boolean} plain value ({@code true} or {@code false}).
     * @param value the boolean
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(boolean value) {
        return BooleanValue.of(TriState.of(value));
    }

    /**
     * Returns a typed {@link TriState} plain value.
     * @param value the state, {@code null} becomes empty
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(@Nullable TriState value) {
        return value == null ? StringValue.EMPTY : BooleanValue.of(value);
    }

    /**
     * Returns a typed enum plain value written as its name.
     * @param value the constant, {@code null} becomes empty
     * @return the resulting parameter
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofValue(@Nullable Enum<?> value) {
        return value == null ? StringValue.EMPTY : new EnumValue(value);
    }

    /**
     * Returns an empty list parameter.
     * @return the empty list
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofList() {
        return CompoundValues.OfList.EMPTY;
    }

    /**
     * Returns a list of the given values.
     * @param value the values, {@code null} and {@link #missing()} elements are skipped
     * @return the resulting list
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofList(@Nullable List<Parameter> value) {
        if (value == null || value.isEmpty()) return CompoundValues.OfList.EMPTY;

        ArrayList<Parameter> copy = new ArrayList<>(value.size());
        for (Parameter parameter : value) {
            if (!isAbsent(parameter)) copy.add(parameter);
        }
        copy.trimToSize();
        return new CompoundValues.OfList(copy);
    }

    /**
     * Returns an empty map parameter.
     * @return the empty map
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofMap() {
        return CompoundValues.OfMap.EMPTY;
    }

    /**
     * Returns a map of the given entries in iteration order.
     * @param value the entries, {@code null} keys and absent values are skipped
     * @return the resulting map
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter ofMap(@Nullable Map<String, Parameter> value) {
        if (value == null || value.isEmpty()) return CompoundValues.OfMap.EMPTY;

        var copy = CaseInsensitive.<Parameter>newLinkedMap(value.size());
        for (Map.Entry<String, Parameter> entry : value.entrySet()) {
            String key = entry.getKey();
            if (key != null && !isAbsent(entry.getValue())) copy.put(key, entry.getValue());
        }
        return new CompoundValues.OfMap(copy);
    }

    /**
     * Parses a top-level list (e.g. {@code v1 v2}). Malformed input is unspecified; see {@link #parseListStrict(String)}.
     * @param inputStr the string to parse
     * @return the parsed list
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter parseList(@NotNull String inputStr) {
        return _parseList(inputStr, false);
    }

    /**
     * Parses a top-level list, rejecting malformed input.
     * @param inputStr the string to parse
     * @return the parsed list
     * @throws IllegalArgumentException on unterminated constructs, stray closing brackets,
     * dangling backslashes, or nesting deeper than {@link #MAX_DEPTH}
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter parseListStrict(@NotNull String inputStr) {
        return _parseList(inputStr, true);
    }

    private static @NotNull Parameter _parseList(@NotNull String inputStr, boolean strict) {
        if (inputStr.isEmpty()) return CompoundValues.OfList.EMPTY;
        char[] input = inputStr.toCharArray();
        return new CompoundValues.OfList(
                new LazyRaw(input, 0, input.length),
                new ParserImpl(input, strict).parseList(0)
        );
    }

    /**
     * Parses a top-level map (e.g. {@code k1:v1 k2:v2}). Malformed input is unspecified; see {@link #parseMapStrict(String)}.
     * @param inputStr the string to parse
     * @return the parsed map
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter parseMap(@NotNull String inputStr) {
        return _parseMap(inputStr, false);
    }

    /**
     * Parses a top-level map, rejecting malformed input.
     * @param inputStr the string to parse
     * @return the parsed map
     * @throws IllegalArgumentException on keys without a colon or any error listed on {@link #parseListStrict(String)}
     */
    @Contract(pure = true)
    static @NotNull @Unmodifiable Parameter parseMapStrict(@NotNull String inputStr) {
        return _parseMap(inputStr, true);
    }

    private static @NotNull Parameter _parseMap(@NotNull String inputStr, boolean strict) {
        if (inputStr.isEmpty()) return CompoundValues.OfMap.EMPTY;
        char[] input = inputStr.toCharArray();
        return new CompoundValues.OfMap(
                new LazyRaw(input, 0, input.length),
                new ParserImpl(input, strict).parseMap(0)
        );
    }

    /**
     * Escapes a value or key, quoting it if empty, starting with {@code <?} or {@code <!}, or
     * containing whitespace, colons, or {@code {}[]}.
     * @param value the string to escape
     * @return the escaped string, or {@code value} itself if unchanged
     */
    @Contract(pure = true)
    static @NotNull String escape(@NotNull String value) {
        int length = value.length();
        if (length == 0) return "''";

        boolean quote = value.startsWith("<?") || value.startsWith("<!");
        int escapes = 0;
        for (int i = 0; i < length; i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '\\', '\'' -> escapes++;
                case '{', '}', '[', ']', ':' -> quote = true;
                default -> { if (Character.isWhitespace(ch)) quote = true; }
            }
        }
        if (escapes == 0 && !quote) return value;

        StringBuilder sb = new StringBuilder(length + escapes + (quote ? 2 : 0));
        if (quote) sb.append('\'');
        for (int i = 0; i < length; i++) {
            char ch = value.charAt(i);
            if (ch == '\\' || ch == '\'') sb.append('\\');
            sb.append(ch);
        }
        if (quote) sb.append('\'');
        return sb.toString();
    }

    /**
     * Removes escaping backslashes ({@code \x} -> {@code x}) while keeping quotes.
     * @param raw the string to unescape
     * @return the unescaped string, or {@code raw} itself if unchanged
     */
    @Contract(pure = true)
    static @NotNull String unescape(@NotNull String raw) {
        int index = raw.indexOf('\\');
        if (index == -1) return raw;

        int length = raw.length();
        StringBuilder sb = new StringBuilder(length - 1).append(raw, 0, index);
        for (; index < length; index++) {
            char ch = raw.charAt(index);
            if (ch == '\\' && index + 1 < length) ch = raw.charAt(++index);
            sb.append(ch);
        }
        return sb.toString();
    }

    /**
     * Path to a nested {@link Parameter} (e.g. {@code servers.0.ports.1}) of key and index steps.
     */
    @FunctionalInterface
    interface Path {
        /**
         * Default step separator.
         */
        char DEFAULT_SPLIT = '.';

        /**
         * Single empty-key path (what {@code ""} parses to).
         */
        Path EMPTY = new PathImpl.Key("");

        /**
         * Empty-step path resolving to the parameter itself.
         */
        Path THIS = from -> from;

        /**
         * Follows this path from {@code from}.
         * @param from the starting parameter
         * @return the nested parameter, or {@link #missing()} if any step is absent
         */
        @Contract(pure = true)
        @NotNull Parameter traverse(@NotNull Parameter from);

        /**
         * Parses a path split by {@code '.'}.
         * @param input the path string
         * @return the parsed path
         */
        @Contract(pure = true)
        static @NotNull Path parse(@NotNull String input) {
            return parse(input, DEFAULT_SPLIT);
        }

        /**
         * Parses a path split by {@code split} (backslash-escaped). Canonical non-negative {@code int}
         * steps become indexes, others become keys. Empty input returns {@link #EMPTY}.
         * @param input the path string
         * @param split the step separator
         * @return the parsed path
         */
        @Contract(pure = true)
        static @NotNull Path parse(@NotNull String input, char split) {
            if (input.isEmpty()) return EMPTY;
            if (input.indexOf(split) < 0) return PathImpl.segment(unescape(input));

            List<Path> steps = new ArrayList<>();
            int start = 0;
            for (int i = 0; i < input.length(); i++) {
                char ch = input.charAt(i);
                if (ch == split) {
                    steps.add(PathImpl.segment(unescape(input.substring(start, i))));
                    start = i + 1;
                } else if (ch == '\\') {
                    i++;
                }
            }
            steps.add(PathImpl.segment(unescape(input.substring(start))));
            return steps.size() == 1 ? steps.getFirst() : new PathImpl.Chain(steps);
        }
    }
}
