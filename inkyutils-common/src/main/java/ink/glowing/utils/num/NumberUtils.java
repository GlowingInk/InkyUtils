package ink.glowing.utils.num;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Helpers for working with numbers.
 */
public final class NumberUtils {
    private NumberUtils() { }

    /**
     * Parses an {@code int}.
     * @param str the string to parse
     * @return the parsed value, or empty if the string is not a number
     * @see Integer#parseInt(String)
     */
    @Contract(pure = true)
    public static @NotNull OptionalInt parseInt(@Nullable String str) {
        if (str == null || str.isEmpty()) return OptionalInt.empty();
        try {
            return OptionalInt.of(Integer.parseInt(str));
        } catch (NumberFormatException _) {
            return OptionalInt.empty();
        }
    }

    /**
     * Parses an {@code int}.
     * @param str the string to parse
     * @param fallback the fallback
     * @return the parsed value, or the fallback if the string is not a number
     * @see Integer#parseInt(String)
     */
    @Contract(value = "null, _ -> param2", pure = true)
    public static int parseInt(@Nullable String str, int fallback) {
        if (str == null || str.isEmpty()) return fallback;
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException _) {
            return fallback;
        }
    }

    /**
     * Parses an {@code int}, with a lazily computed fallback.
     * @param str the string to parse
     * @param fallback the supplier of the fallback, called only if the string is not a number
     * @return the parsed value, or the fallback if the string is not a number
     * @see #parseInt(String, int)
     */
    public static int parseInt(@Nullable String str, @NotNull IntSupplier fallback) {
        if (str == null || str.isEmpty()) return fallback.getAsInt();
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException _) {
            return fallback.getAsInt();
        }
    }

    /**
     * Parses a {@code long}.
     * @param str the string to parse
     * @return the parsed value, or empty if the string is not a number
     * @see Long#parseLong(String)
     */
    @Contract(pure = true)
    public static @NotNull OptionalLong parseLong(@Nullable String str) {
        if (str == null || str.isEmpty()) return OptionalLong.empty();
        try {
            return OptionalLong.of(Long.parseLong(str));
        } catch (NumberFormatException _) {
            return OptionalLong.empty();
        }
    }

    /**
     * Parses a {@code long}.
     * @param str the string to parse
     * @param fallback the fallback
     * @return the parsed value, or the fallback if the string is not a number
     * @see Long#parseLong(String)
     */
    @Contract(value = "null, _ -> param2", pure = true)
    public static long parseLong(@Nullable String str, long fallback) {
        if (str == null || str.isEmpty()) return fallback;
        try {
            return Long.parseLong(str);
        } catch (NumberFormatException _) {
            return fallback;
        }
    }

    /**
     * Parses a {@code long}, with a lazily computed fallback.
     * @param str the string to parse
     * @param fallback the supplier of the fallback, called only if the string is not a number
     * @return the parsed value, or the fallback if the string is not a number
     * @see #parseLong(String, long)
     */
    public static long parseLong(@Nullable String str, @NotNull LongSupplier fallback) {
        if (str == null || str.isEmpty()) return fallback.getAsLong();
        try {
            return Long.parseLong(str);
        } catch (NumberFormatException _) {
            return fallback.getAsLong();
        }
    }

    /**
     * Parses a {@code double}.
     * @param str the string to parse
     * @return the parsed value, or empty if the string is not a number
     * @see Double#parseDouble(String)
     */
    @Contract(pure = true)
    public static @NotNull OptionalDouble parseDouble(@Nullable String str) {
        if (str == null || str.isEmpty()) return OptionalDouble.empty();
        try {
            return OptionalDouble.of(Double.parseDouble(str));
        } catch (NumberFormatException _) {
            return OptionalDouble.empty();
        }
    }

    /**
     * Parses a {@code double}.
     * @param str the string to parse
     * @param fallback the fallback
     * @return the parsed value, or the fallback if the string is not a number
     * @see Double#parseDouble(String)
     */
    @Contract(value = "null, _ -> param2", pure = true)
    public static double parseDouble(@Nullable String str, double fallback) {
        if (str == null || str.isEmpty()) return fallback;
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException _) {
            return fallback;
        }
    }

    /**
     * Parses a {@code double}, with a lazily computed fallback.
     * @param str the string to parse
     * @param fallback the supplier of the fallback, called only if the string is not a number
     * @return the parsed value, or the fallback if the string is not a number
     * @see #parseDouble(String, double)
     */
    public static double parseDouble(@Nullable String str, @NotNull DoubleSupplier fallback) {
        if (str == null || str.isEmpty()) return fallback.getAsDouble();
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException _) {
            return fallback.getAsDouble();
        }
    }

    /**
     * Parses a number into the narrowest of {@code Integer}, {@code Long} and {@code Double} that holds it.
     * Only plain decimal numbers are accepted, like {@code -12}, {@code 6.5} or {@code 1e3}: no whitespace,
     * {@code NaN}, {@code Infinity}, hexadecimal or type suffixes.
     * @param str the string to parse
     * @return the parsed number, or empty if the string is not a number
     */
    @Contract(pure = true)
    public static @NotNull Optional<Number> parseNumber(@Nullable String str) {
        return Optional.ofNullable(parseNumber(str, null));
    }

    /**
     * Parses a number into the narrowest of {@code Integer}, {@code Long} and {@code Double} that holds it.
     * Only plain decimal numbers are accepted, like {@code -12}, {@code 6.5} or {@code 1e3}: no whitespace,
     * {@code NaN}, {@code Infinity}, hexadecimal or type suffixes.
     * @param str the string to parse
     * @param fallback the fallback
     * @return the parsed number, or the fallback if the string is not a number
     */
    @Contract(value = "null, _ -> param2", pure = true)
    public static @Nullable Number parseNumber(@Nullable String str, @Nullable Number fallback) {
        if (str == null || str.isEmpty()) return fallback;
        int length = str.length();
        boolean negative = str.charAt(0) == '-';
        int digitsFrom = negative || str.charAt(0) == '+' ? 1 : 0;
        long negated = 0;
        int i = digitsFrom;
        for (; i < length; i++) {
            char ch = str.charAt(i);
            if (!isAsciiDigit(ch)) break;
            int digit = ch - '0';
            if (negated < Long.MIN_VALUE / 10 || negated * 10 < Long.MIN_VALUE + digit) break;
            negated = negated * 10 - digit;
        }
        if (i == length && i > digitsFrom && (negative || negated != Long.MIN_VALUE)) {
            long value = negative ? negated : -negated;
            if (value == (int) value) return (int) value;
            return value;
        }

        i = skipDigits(str, i);
        boolean hasDigits = i > digitsFrom;
        if (i < length && str.charAt(i) == '.') {
            int fracStart = i + 1;
            i = skipDigits(str, fracStart);
            hasDigits |= i > fracStart;
        }
        if (!hasDigits) return fallback;
        if (i < length && (str.charAt(i) == 'e' || str.charAt(i) == 'E')) {
            i++;
            if (i < length && (str.charAt(i) == '+' || str.charAt(i) == '-')) i++;
            int expStart = i;
            i = skipDigits(str, expStart);
            if (i == expStart) return fallback;
        }
        return i == length ? Double.parseDouble(str) : fallback;
    }

    private static int skipDigits(String str, int i) {
        while (i < str.length() && isAsciiDigit(str.charAt(i))) i++;
        return i;
    }

    /**
     * Checks whether the character is an ASCII digit ({@code '0'}..{@code '9'}).
     * @param ch the character to check
     * @return {@code true} if {@code ch} is an ASCII digit
     */
    @Contract(pure = true)
    public static boolean isAsciiDigit(char ch) {
        return ch >= '0' && ch <= '9';
    }

    /**
     * Parses a number into the narrowest of {@code Integer}, {@code Long} and {@code Double} that holds it,
     * with a lazily computed fallback.
     * @param str the string to parse
     * @param fallback the supplier of the fallback, called only if the string is not a number
     * @return the parsed number, or the fallback if the string is not a number
     */
    public static @Nullable Number parseNumberOrGet(@Nullable String str, @NotNull Supplier<? extends Number> fallback) {
        Number value = parseNumber(str, null);
        return value != null ? value : fallback.get();
    }

    /**
     * Compares a {@code long} with a {@code double} exactly, without rounding the {@code long} to a {@code double}
     * as {@code a < b} does: {@code 2^53 + 1} is greater than {@code 2^53} as a {@code double}.
     * Zeros of both signs are equal to {@code 0}, and {@code NaN} is greater than any {@code long},
     * like in {@link Double#compare(double, double)}.
     * @param tested the {@code long} to compare
     * @param against the {@code double} to compare
     * @return a negative number if {@code tested} is less than {@code against}, zero if they are equal,
     * and a positive number if {@code tested} is greater
     */
    @Contract(pure = true)
    public static int compare(long tested, double against) {
        if (Double.isNaN(against) || against >= -(double) Long.MIN_VALUE) return -1;
        if (against < Long.MIN_VALUE) return 1;
        long whole = (long) against;
        return tested != whole ? Long.compare(tested, whole) : against > whole ? -1 : against < whole ? 1 : 0;
    }

    /**
     * Checks whether two {@code double} values are equal within the given {@code epsilon}
     * ({@code |a - b| <= epsilon}).
     * <p>
     * Equal infinities and zeros of both signs are equal; {@code NaN} is never equal to anything,
     * and a negative or {@code NaN} epsilon is treated as {@code 0}.
     * @param a the first value
     * @param b the second value
     * @param epsilon the maximum allowed difference
     * @return {@code true} if {@code a} and {@code b} are within {@code epsilon} of each other
     */
    @Contract(pure = true)
    public static boolean fuzzyEquals(double a, double b, double epsilon) {
        return a == b || Math.abs(a - b) <= epsilon;
    }
}
