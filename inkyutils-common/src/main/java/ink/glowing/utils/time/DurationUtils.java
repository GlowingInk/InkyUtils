package ink.glowing.utils.time;

import ink.glowing.utils.Comparison;
import ink.glowing.utils.hash.CaseInsensitive;
import ink.glowing.utils.num.NumberUtils;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalUnit;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.StringTokenizer;
import java.util.function.Function;

import static it.unimi.dsi.fastutil.objects.Object2ObjectMaps.unmodifiable;

/**
 * Utilities for {@link Duration}.
 */
public final class DurationUtils {
    private DurationUtils() { }

    /**
     * The longest possible {@link Duration}: {@link Long#MAX_VALUE} seconds and
     * 999,999,999 nanoseconds. Same as the duration of {@link ChronoUnit#FOREVER}.
     */
    public static final Duration MAX_DURATION = Duration.ofSeconds(Long.MAX_VALUE, 999_999_999);

    /**
     * The most negative {@link Duration}: {@link Long#MIN_VALUE} seconds and 0 nanoseconds.
     */
    public static final Duration MIN_DURATION = Duration.ofSeconds(Long.MIN_VALUE);

    /**
     * The most negative {@link Duration} that can be negated without overflowing:
     * {@link Long#MIN_VALUE} seconds and 1 nanosecond. Same as {@link #MAX_DURATION}{@code .negated()}.
     */
    public static final Duration SAFE_MIN_DURATION = MAX_DURATION.negated();

    private static final String SAFE_MIN_DURATION_STRING = SAFE_MIN_DURATION.getSeconds() + "s " + SAFE_MIN_DURATION.getNano() + "ns";

    /**
     * {@link #DEFAULT_UNITS} as a map.
     */
    public static final @Unmodifiable Map<String, TemporalUnit> DEFAULT_UNITS_MAP = unmodifiable(CaseInsensitive.newLinkedMap(Map.of(
            "ns", ChronoUnit.NANOS,
            "ms", ChronoUnit.MILLIS,
            "s", ChronoUnit.SECONDS,
            "m", ChronoUnit.MINUTES,
            "h", ChronoUnit.HOURS,
            "d", ChronoUnit.DAYS,
            "", ChronoUnit.SECONDS
    )));

    /**
     * The units used by {@link #parseDuration(String)} and {@link #parseDurationStrict(String)}: {@code ns}, {@code ms},
     * {@code s}, {@code m}, {@code h} and {@code d}, and an empty suffix counts as seconds. Case-insensitive.
     */
    public static final Function<String, @Nullable TemporalUnit> DEFAULT_UNITS = unit -> switch (unit.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT)) {
        case "ns" -> ChronoUnit.NANOS;
        case "ms" -> ChronoUnit.MILLIS;
        case "s", "" -> ChronoUnit.SECONDS;
        case "m" -> ChronoUnit.MINUTES;
        case "h" -> ChronoUnit.HOURS;
        case "d" -> ChronoUnit.DAYS;
        default -> null;
    };

    /**
     * Checks whether at least the required duration has passed between two points in time.
     * <p>
     * For example, {@code hasElapsed(lastUse, Instant.now(), cooldown)} tells whether a cooldown is over.
     * @param past the earlier point in time
     * @param now the latter point in time
     * @param required the minimal duration that must pass
     * @return {@code true} if the duration between {@code past} and {@code now} is at least {@code required}
     * @throws java.time.DateTimeException if the duration between the temporals cannot be obtained
     * @throws ArithmeticException if the calculation overflows
     * @see Duration#between(Temporal, Temporal)
     */
    public static boolean hasElapsed(@NotNull Temporal past, @NotNull Temporal now, @NotNull Duration required) {
        return !Duration.between(past, now).minus(required).isNegative();
    }

    /**
     * Parses a duration using {@link #DEFAULT_UNITS}.
     * @param input the string to parse
     * @return the sum of all parts, or empty if the input is invalid or the total duration overflows
     * @see #parseDurationStrict(String)
     */
    @Contract(pure = true)
    public static @NotNull Optional<Duration> parseDuration(@NotNull String input) {
        return parseDuration(input, DEFAULT_UNITS);
    }

    /**
     * Parses a duration like {@link #parseDurationStrict(String, Function)}, but returns empty instead of throwing.
     * @param input the string to parse
     * @param units resolves a suffix to its unit, or {@code null} if the suffix is unknown
     * @return the sum of all parts, or empty if the input is invalid or the total duration overflows
     */
    public static @NotNull Optional<Duration> parseDuration(@NotNull String input, @NotNull Function<String, ? extends @Nullable TemporalUnit> units) {
        try {
            return Optional.of(parseDurationStrict(input, units));
        } catch (IllegalArgumentException | ArithmeticException _) {
            return Optional.empty();
        }
    }

    /**
     * Parses a duration using {@link #DEFAULT_UNITS}, rejecting invalid input.
     * @param input the string to parse
     * @return the sum of all parts
     * @throws IllegalArgumentException if the input is invalid
     * @throws NumberFormatException if a part's number does not fit in a {@code long}
     * @throws ArithmeticException if the total duration overflows
     * @see #parseDurationStrict(String, Function)
     * @see #DEFAULT_UNITS
     */
    @Contract(pure = true)
    public static @NotNull Duration parseDurationStrict(@NotNull String input) {
        return parseDurationStrict(input, DEFAULT_UNITS);
    }

    /**
     * Parses a duration from whitespace-separated parts, each an integer followed by
     * an optional unit suffix, and sums them. Blank input gives {@link Duration#ZERO}.
     * A part with a leading {@code -} is negative.
     * <p>
     * For example, with the default units {@code "1h 30m"} and {@code "90m"} parse to the same
     * duration, {@code "-1h -30m"} parses to its negation, and {@code "1h -30m"} parses to 30 minutes.
     * <p>
     * Units with an estimated duration, such as {@link ChronoUnit#MONTHS}, count as their
     * {@linkplain TemporalUnit#getDuration() estimated duration}, e.g. a month is 1/12 of 365.2425 days.
     * @param input the string to parse
     * @param units resolves a suffix to its unit, or {@code null} if the suffix is unknown
     * @return the sum of all parts
     * @throws IllegalArgumentException if a part is malformed or has an unknown suffix
     * @throws NumberFormatException if a part's number does not fit in a {@code long}
     * @throws ArithmeticException if the total duration overflows
     */
    public static @NotNull Duration parseDurationStrict(@NotNull String input, @NotNull Function<String, ? extends @Nullable TemporalUnit> units) {
        if (input.isBlank()) return Duration.ZERO;

        StringTokenizer parts = new StringTokenizer(input);
        Duration result = Duration.ZERO;
        while (parts.hasMoreTokens()) {
            String part = parts.nextToken();
            int digitsStart = part.startsWith("-") ? 1 : 0;
            int digitsEnd = digitsStart;
            while (digitsEnd < part.length() && NumberUtils.isAsciiDigit(part.charAt(digitsEnd))) {
                digitsEnd++;
            }
            if (digitsEnd == digitsStart) {
                throw new IllegalArgumentException("Invalid duration: " + part);
            }
            long value = Long.parseLong(part.substring(0, digitsEnd));
            String suffix = part.substring(digitsEnd);
            TemporalUnit unit = units.apply(suffix);
            if (unit == null) {
                throw new IllegalArgumentException("Invalid duration: " + part);
            }
            result = unit.isDurationEstimated()
                    ? result.plus(unit.getDuration().multipliedBy(value))
                    : result.plus(value, unit);
        }
        return result;
    }

    /**
     * Formats a duration as space-separated parts in days, hours, minutes, seconds, milliseconds and
     * nanoseconds, skipping zero parts, e.g. {@code "1h 30m"}. Negative durations get a {@code -} on every part,
     * e.g. {@code "-1h -30m"}. The result can be parsed back by {@link #parseDurationStrict(String)}.
     * @param duration the duration to format
     * @return the formatted duration
     * @throws ArithmeticException if the duration is {@link #MIN_DURATION}, which cannot be negated
     */
    @Contract(pure = true)
    public static @NotNull String serializeDurationStrict(@NotNull Duration duration) {
        return _serializeDuration(duration, true);
    }

    /**
     * Formats a duration like {@link #serializeDurationStrict(Duration)}, but does not throw for
     * {@link #MIN_DURATION}. That value is formatted directly as seconds instead.
     * @param duration the duration to format
     * @return the formatted duration
     */
    @Contract(pure = true)
    public static @NotNull String serializeDuration(@NotNull Duration duration) {
        return _serializeDuration(duration, false);
    }

    @Contract(pure = true)
    private static @NotNull String _serializeDuration(@NotNull Duration duration, boolean strict) {
        if (duration.isZero()) return "0";
        if (duration.isNegative()) return switch (Comparison.of(duration, SAFE_MIN_DURATION)) {
            case ABOVE -> "-" + _serializeDuration(duration.negated(), strict).replace(" ", " -");
            case EQUAL -> SAFE_MIN_DURATION_STRING;
            case BELOW -> {
                if (strict) throw new ArithmeticException("Duration cannot be negated: " + duration);
                yield SAFE_MIN_DURATION_STRING;
            }
        };

        StringBuilder durationStr = new StringBuilder();

        appendTime(duration.toDaysPart(), "d", durationStr);
        appendTime(duration.toHoursPart(), "h", durationStr);
        appendTime(duration.toMinutesPart(), "m", durationStr);
        appendTime(duration.toSecondsPart(), "s", durationStr);
        appendTime(duration.toMillisPart(), "ms", durationStr);
        appendTime(duration.toNanosPart() % 1_000_000, "ns", durationStr);

        return durationStr.substring(0, durationStr.length() - 1);
    }

    private static void appendTime(long value, @NotNull String unit, @NotNull StringBuilder durationStr) {
        if (value != 0) durationStr.append(value).append(unit).append(' ');
    }
}