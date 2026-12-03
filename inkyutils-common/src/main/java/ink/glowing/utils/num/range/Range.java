package ink.glowing.utils.num.range;

import ink.glowing.utils.Matchable;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An interval of numbers between two bounds, each either inclusive or exclusive,
 * or {@linkplain Bound#infinite() infinite} to leave that side unbounded.
 * <p>
 * Ranges are made of numbers, like {@code Range.of(1, 7)}, of bounds, like
 * {@code Range.of(Bound.exclusive(1), Bound.infinite())}, or parsed from strings like {@code [1, 7)}:
 * a square bracket makes its bound inclusive, a round one exclusive, and an empty bound like in {@code [1, )}
 * leaves its side unbounded.
 * <p>
 * A range without any number in it, like {@code [7, 1]} or {@code (1, 1)}, is {@link #EMPTY}.
 */
public final class Range implements Matchable<Range> {
    /**
     * The range that contains nothing: one whose bounds leave no number between them or has an invalid bound.
     */
    public static final Range EMPTY = new Range(Bound.Invalid.INSTANCE, Bound.Invalid.INSTANCE);

    /**
     * The unbounded range, which contains every number but {@link Double#NaN}.
     */
    public static final Range ALL = new Range(Bound.Infinite.INSTANCE, Bound.Infinite.INSTANCE);

    private final @NotNull Bound min;
    private final @NotNull Bound max;
    private final long minLong;
    private final long maxLong;
    private final double minDouble;
    private final double maxDouble;

    private Range(@NotNull Bound min, @NotNull Bound max) {
        this.min = min;
        this.max = max;
        boolean hasLong = min.hasLong(false) && max.hasLong(true);
        this.minLong = hasLong ? min.effectiveLong(false) : Long.MAX_VALUE;
        this.maxLong = hasLong ? max.effectiveLong(true) : Long.MIN_VALUE;
        this.minDouble = min.effectiveDouble(false);
        this.maxDouble = max.effectiveDouble(true);
    }

    /**
     * Returns a range of the bounds.
     * @param min the lower bound
     * @param max the upper bound
     * @return the range, or {@link #EMPTY} if either bound is invalid or no number is between them
     */
    @Contract(pure = true)
    public static @NotNull Range of(@NotNull Bound min, @NotNull Bound max) {
        Range range = new Range(normalize(min, false), normalize(max, true));
        return range.minDouble <= range.maxDouble || range.minLong <= range.maxLong ? range : EMPTY;
    }

    /**
     * Returns the range {@code [minInclusive, maxExclusive)}.
     * @param minInclusive the lower bound value, inclusive
     * @param maxExclusive the upper bound value, exclusive
     * @return the range, or {@link #EMPTY} if {@code minInclusive} is not less than {@code maxExclusive}
     */
    @Contract(pure = true)
    public static @NotNull Range of(long minInclusive, long maxExclusive) {
        return of(Bound.inclusive(minInclusive), Bound.exclusive(maxExclusive));
    }

    /**
     * Returns the range {@code [minInclusive, maxExclusive)}. An infinite value leaves its side
     * unbounded.
     * @param minInclusive the lower bound value, inclusive
     * @param maxExclusive the upper bound value, exclusive
     * @return the range, or {@link #EMPTY} if either value is {@code NaN},
     *          an infinity on the opposite side, or {@code minInclusive} is not less than {@code maxExclusive}
     */
    @Contract(pure = true)
    public static @NotNull Range of(double minInclusive, double maxExclusive) {
        return of(Bound.inclusive(minInclusive), Bound.exclusive(maxExclusive));
    }

    private static @NotNull Bound normalize(@NotNull Bound bound, boolean upper) {
        return bound instanceof Bound.OfDouble(double value, boolean _) && Double.isInfinite(value)
                ? (value > 0 == upper ? Bound.Infinite.INSTANCE : Bound.Invalid.INSTANCE)
                : bound;
    }

    /**
     * Parses a range like {@code [12, 6.5)}.
     * @param str the string to parse
     * @return the parsed range, or {@link #EMPTY} if the string is malformed
     * @see Range#parse(String, Range)
     */
    @Contract(pure = true)
    public static @NotNull Range parse(@NotNull String str) {
        return parse(str, EMPTY);
    }

    /**
     * Parses a range like {@code [12, 6.5)}.
     * @param str the string to parse
     * @param fallback the range to return if the string is malformed
     * @return the parsed range, {@link #EMPTY} if no number is between its bounds, or {@code fallback} if the string is malformed
     */
    @Contract(value = "_, !null -> !null", pure = true)
    public static @Nullable Range parse(@NotNull String str, @Nullable Range fallback) {
        String range = str.strip();
        int comma = range.indexOf(',');
        if (comma < 0) return fallback;
        char open = range.charAt(0);
        if (open != '[' && open != '(') return fallback;
        char close = range.charAt(range.length() - 1);
        if (close != ']' && close != ')') return fallback;
        Bound min = Bound.parse(range.substring(1, comma), open == '[', null);
        Bound max = Bound.parse(range.substring(comma + 1, range.length() - 1), close == ']', null);
        if (min == null || max == null) return fallback;
        return of(min, max);
    }

    /**
     * Parses a range like {@code [12, 6.5)}.
     * @param str the string to parse
     * @return the parsed range, or {@link #EMPTY} if no number is between its bounds
     * @throws IllegalArgumentException if the string is malformed
     */
    @Contract(pure = true)
    public static @NotNull Range parseStrict(@NotNull String str) {
        Range range = parse(str, null);
        if (range == null) throw new IllegalArgumentException("Invalid range: " + str);
        return range;
    }

    /**
     * Returns the lower bound.
     * @return the lower bound
     */
    @Contract(pure = true)
    public @NotNull Bound min() {
        return min;
    }

    /**
     * Returns the upper bound.
     * @return the upper bound
     */
    @Contract(pure = true)
    public @NotNull Bound max() {
        return max;
    }

    /**
     * Returns whether this range contains no numbers.
     * @return {@code true} if this is {@link #EMPTY}
     */
    @Contract(pure = true)
    public boolean isEmpty() {
        return this == EMPTY;
    }

    /**
     * Returns whether the value is in this range.
     * @param value the value to check
     * @return {@code true} if the value is between the bounds
     */
    @Contract(pure = true)
    public boolean contains(long value) {
        return minLong <= value && value <= maxLong;
    }

    /**
     * Returns whether the value is in this range. {@code NaN} is in no range.
     * @param value the value to check
     * @return {@code true} if the value is between the bounds
     */
    @Contract(pure = true)
    public boolean contains(double value) {
        return minDouble <= value && value <= maxDouble;
    }

    /**
     * Checks whether the other range has the same bounds, regardless of their types:
     * {@code [1, 2]} matches {@code [1.0, 2.0]}.
     * @param other the range to compare with
     * @return {@code true} if both bounds match
     * @see Bound#matches(Bound)
     */
    @Override
    @Contract(pure = true)
    public boolean matches(@NotNull Range other) {
        return min.matches(other.min) && max.matches(other.max);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        return obj == this || obj instanceof Range other && min.equals(other.min) && max.equals(other.max);
    }

    @Override
    public int hashCode() {
        return 31 * min.hashCode() + max.hashCode();
    }

    @Override
    public @NotNull String toString() {
        return (min.inclusive() ? "[" : "(") + min + ", " + max + (max.inclusive() ? "]" : ")");
    }
}
