package ink.glowing.utils;

import ink.glowing.utils.bool.TriState;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;

/**
 * Interfaces for values convertible to common types.
 */
public sealed interface Convertable {
    /**
     * A value convertible to an {@code int}.
     */
    non-sealed interface OfInt extends Convertable {
        /**
         * Returns this value as an {@code int}.
         * @return the value, or empty if absent or invalid
         */
        @Contract(pure = true)
        @NotNull OptionalInt asInt();

        /**
         * Returns this value as an {@code int}.
         * @param fallback the fallback if absent or invalid
         * @return the value, or the fallback
         */
        @Contract(pure = true)
        default int asInt(int fallback) {
            return asInt().orElse(fallback);
        }

        /**
         * Returns this value as an {@code int}, with a lazy fallback.
         * @param fallback the fallback supplier
         * @return the value, or the fallback
         */
        default int asInt(@NotNull IntSupplier fallback) {
            return asInt().orElseGet(fallback);
        }
    }

    /**
     * A value convertible to a {@code long}.
     */
    non-sealed interface OfLong extends Convertable {
        /**
         * Returns this value as a {@code long}.
         * @return the value, or empty if absent or invalid
         */
        @Contract(pure = true)
        @NotNull OptionalLong asLong();

        /**
         * Returns this value as a {@code long}.
         * @param fallback the fallback if absent or invalid
         * @return the value, or the fallback
         */
        @Contract(pure = true)
        default long asLong(long fallback) {
            return asLong().orElse(fallback);
        }

        /**
         * Returns this value as a {@code long}, with a lazy fallback.
         * @param fallback the fallback supplier
         * @return the value, or the fallback
         */
        default long asLong(@NotNull LongSupplier fallback) {
            return asLong().orElseGet(fallback);
        }
    }

    /**
     * A value convertible to a {@code double}.
     */
    non-sealed interface OfDouble extends Convertable {
        /**
         * Returns this value as a {@code double}.
         * @return the value, or empty if absent or invalid
         */
        @Contract(pure = true)
        @NotNull OptionalDouble asDouble();

        /**
         * Returns this value as a {@code double}.
         * @param fallback the fallback if absent or invalid
         * @return the value, or the fallback
         */
        @Contract(pure = true)
        default double asDouble(double fallback) {
            return asDouble().orElse(fallback);
        }

        /**
         * Returns this value as a {@code double}, with a lazy fallback.
         * @param fallback the fallback supplier
         * @return the value, or the fallback
         */
        default double asDouble(@NotNull DoubleSupplier fallback) {
            return asDouble().orElseGet(fallback);
        }
    }

    /**
     * A value convertible to a {@link TriState}.
     */
    non-sealed interface OfTriState extends Convertable {
        /**
         * Returns this value as a {@link TriState}.
         * @return the state
         */
        @Contract(pure = true)
        @NotNull TriState asTriState();
    }

    /**
     * A value convertible to a {@code boolean}.
     */
    non-sealed interface OfBoolean extends Convertable {
        /**
         * Returns this value as a {@code boolean}.
         * @param fallback the fallback if absent or unrecognized
         * @return the value, or the fallback
         */
        @Contract(pure = true)
        boolean asBoolean(boolean fallback);

        /**
         * Returns this value as a {@code boolean}, defaulting to {@code false}.
         * @return the value, or {@code false} if absent or unrecognized
         */
        @Contract(pure = true)
        default boolean asBoolean() {
            return asBoolean(false);
        }

        /**
         * Returns this value as a {@code boolean}, with a lazy fallback.
         * @param fallback the fallback supplier
         * @return the value, or the fallback
         */
        boolean asBoolean(@NotNull BooleanSupplier fallback);
    }

    /**
     * A value convertible to an enum constant.
     */
    non-sealed interface OfEnum extends Convertable {
        /**
         * Returns this value as a constant of the enum.
         * @param <$Enum> the enum type
         * @param type the enum class
         * @param fallback the fallback if absent or unmatched
         * @return the matching constant, or the fallback
         */
        @Contract(value = "_, !null -> !null", pure = true)
        <$Enum extends Enum<$Enum>> @Nullable $Enum asEnum(@NotNull Class<$Enum> type, @Nullable $Enum fallback);

        /**
         * Returns this value as a constant of the enum.
         * @param <$Enum> the enum type
         * @param type the enum class
         * @return the matching constant, or empty if absent or unmatched
         */
        @Contract(pure = true)
        default <$Enum extends Enum<$Enum>> @NotNull Optional<$Enum> asEnum(@NotNull Class<$Enum> type) {
            return Optional.ofNullable(asEnum(type, null));
        }

        /**
         * Returns this value as a constant of the fallback's enum.
         * @param <$Enum> the enum type
         * @param fallback the fallback, which also gives the enum
         * @return the matching constant, or the fallback
         */
        @Contract(pure = true)
        default <$Enum extends Enum<$Enum>> @NotNull $Enum asEnum(@NotNull $Enum fallback) {
            return asEnum(fallback.getDeclaringClass(), fallback);
        }
    }
}
