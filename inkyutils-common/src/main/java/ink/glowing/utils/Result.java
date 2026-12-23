package ink.glowing.utils;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;
import java.util.function.*;

/**
 * The outcome of an operation that either succeeded with a value ({@link Ok}) or failed with a {@link Throwable} ({@link Err}).
 * @param <$Success> the type of the success value
 */
public sealed interface Result<$Success> permits Result.Ok, Result.Err {
    /**
     * Returns a successful result holding the given value.
     * @param <$Success> the type of the success value
     * @param value the success value
     * @return a new {@link Object.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static <$Success> @NotNull Object.Ok<$Success> ok($Success value) {
        return new Object.Ok<>(value);
    }

    /**
     * Returns a successful {@code boolean} result.
     * @param value the success value
     * @return {@link Boolean.Ok#TRUE} or {@link Boolean.Ok#FALSE}
     */
    @Contract(pure = true)
    static @NotNull Boolean.Ok ok(boolean value) {
        return value ? Boolean.Ok.TRUE : Boolean.Ok.FALSE;
    }

    /**
     * Returns a successful {@code byte} result.
     * @param value the success value
     * @return a new {@link Byte.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Byte.Ok ok(byte value) {
        return new Byte.Ok(value);
    }

    /**
     * Returns a successful {@code short} result.
     * @param value the success value
     * @return a new {@link Short.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Short.Ok ok(short value) {
        return new Short.Ok(value);
    }

    /**
     * Returns a successful {@code char} result.
     * @param value the success value
     * @return a new {@link Char.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Char.Ok ok(char value) {
        return new Char.Ok(value);
    }

    /**
     * Returns a successful {@code int} result.
     * @param value the success value
     * @return a new {@link Int.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Int.Ok ok(int value) {
        return new Int.Ok(value);
    }

    /**
     * Returns a successful {@code long} result.
     * @param value the success value
     * @return a new {@link Long.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Long.Ok ok(long value) {
        return new Long.Ok(value);
    }

    /**
     * Returns a successful {@code float} result.
     * @param value the success value
     * @return a new {@link Float.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Float.Ok ok(float value) {
        return new Float.Ok(value);
    }

    /**
     * Returns a successful {@code double} result.
     * @param value the success value
     * @return a new {@link Double.Ok}
     */
    @Contract(value = "_ -> new", pure = true)
    static @NotNull Double.Ok ok(double value) {
        return new Double.Ok(value);
    }

    /**
     * Returns a failed result holding the given error.
     * @param <$Success> the success type when used as a {@link Result}
     * @param err the error
     * @return a new {@link Err}
     */
    @Contract(value = "_ -> new", pure = true)
    static <$Success> @NotNull Err<$Success> err(@NotNull Throwable err) {
        return new Err<>(err);
    }

    /**
     * Calls the supplier, returning {@link Object.Ok} or {@link Err} if a {@link RuntimeException} is thrown.
     * Errors are not caught.
     * @param <$Success> the type of the success value
     * @param supplier the supplier to call
     * @return the outcome
     */
    static <$Success> @NotNull Result<$Success> of(@NotNull Supplier<? extends $Success> supplier) {
        try {
            return ok(supplier.get());
        } catch (RuntimeException e) {
            return err(e);
        }
    }

    /**
     * Calls the supplier, returning {@link Boolean.Ok} or {@link Err} if a {@link RuntimeException} is thrown.
     * Errors are not caught.
     * @param supplier the supplier to call
     * @return the outcome
     */
    static @NotNull Boolean of(@NotNull BooleanSupplier supplier) {
        try {
            return ok(supplier.getAsBoolean());
        } catch (RuntimeException e) {
            return err(e);
        }
    }

    /**
     * Calls the supplier, returning {@link Int.Ok} or {@link Err} if a {@link RuntimeException} is thrown.
     * Errors are not caught.
     * @param supplier the supplier to call
     * @return the outcome
     */
    static @NotNull Int of(@NotNull IntSupplier supplier) {
        try {
            return ok(supplier.getAsInt());
        } catch (RuntimeException e) {
            return err(e);
        }
    }

    /**
     * Calls the supplier, returning {@link Long.Ok} or {@link Err} if a {@link RuntimeException} is thrown.
     * Errors are not caught.
     * @param supplier the supplier to call
     * @return the outcome
     */
    static @NotNull Long of(@NotNull LongSupplier supplier) {
        try {
            return ok(supplier.getAsLong());
        } catch (RuntimeException e) {
            return err(e);
        }
    }

    /**
     * Calls the supplier, returning {@link Double.Ok} or {@link Err} if a {@link RuntimeException} is thrown.
     * Errors are not caught.
     * @param supplier the supplier to call
     * @return the outcome
     */
    static @NotNull Double of(@NotNull DoubleSupplier supplier) {
        try {
            return ok(supplier.getAsDouble());
        } catch (RuntimeException e) {
            return err(e);
        }
    }

    /**
     * Returns whether this result is a success.
     * @return {@code true} if ok
     */
    @Contract(pure = true)
    default boolean isOk() {
        return true;
    }

    /**
     * Returns whether this result is a failure.
     * @return {@code true} if an error
     */
    @Contract(pure = true)
    default boolean isErr() {
        return false;
    }

    /**
     * Returns the success value, or throws {@link IllegalStateException} with the error as cause if this is {@link Err}.
     * @return the success value
     * @throws IllegalStateException if this is {@link Err}
     */
    @Contract(pure = true)
    $Success ok();

    /**
     * Returns the error if this is {@link Err}, or {@code null} if ok.
     * @return the error, or {@code null}
     */
    @Contract(pure = true)
    default @Nullable Throwable err() {
        return null;
    }

    /**
     * Returns the success value, or {@code fallback} if this is {@link Err}.
     * @param fallback the value to return on error
     * @return the success value, or the fallback
     */
    @Contract(pure = true)
    default $Success orElse($Success fallback) {
        return ok();
    }

    /**
     * Returns the success value, or the supplied fallback if this is {@link Err}.
     * The supplier is called only on error.
     * @param fallback the supplier of the fallback value
     * @return the success value, or the supplied fallback
     */
    default $Success orElseGet(@NotNull Supplier<? extends $Success> fallback) {
        return ok();
    }

    /**
     * Runs the action with the success value if ok.
     * @param action the action to run
     */
    default void ifOk(@NotNull Consumer<? super $Success> action) {
        action.accept(ok());
    }

    /**
     * Runs the action with the error if this is {@link Err}.
     * @param action the action to run
     */
    default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

    /**
     * Maps the success value if ok, preserving {@link Err}.
     * @param <$Mapped> the mapped value type
     * @param mapper the mapping function
     * @return a mapped result
     */
    default <$Mapped> @NotNull Result<$Mapped> map(@NotNull Function<? super $Success, ? extends $Mapped> mapper) {
        return new Object.Ok<>(mapper.apply(ok()));
    }

    /**
     * Flat-maps the success value if ok, preserving {@link Err}.
     * @param <$Mapped> the mapped value type
     * @param mapper the mapping function
     * @return the mapped result
     */
    default <$Mapped> @NotNull Result<$Mapped> flatMap(@NotNull Function<? super $Success, ? extends @NotNull Result<$Mapped>> mapper) {
        return mapper.apply(ok());
    }

    /**
     * Converts this result into an {@link Optional}, discarding any error.
     * @return an {@link Optional} of the success value, or empty on {@link Err} or {@code null} value
     */
    @Contract(pure = true)
    default @NotNull Optional<$Success> toOptional() {
        return Optional.ofNullable(ok());
    }

    /**
     * A successful {@link Result} holding a value.
     * @param <$Success> the type of the success value
     */
    sealed interface Ok<$Success> extends Result<$Success> permits Object.Ok,
            Boolean.Ok, Byte.Ok, Short.Ok, Char.Ok, Int.Ok, Long.Ok, Float.Ok, Double.Ok { }

    /**
     * Container for reference-typed {@link Result.Ok} values.
     */
    final class Object {
        private Object() { }

        /**
         * A successful {@link Result} holding a reference value.
         * @param <$Success> the type of the success value
         * @param ok the success value
         */
        public record Ok<$Success>($Success ok) implements Result.Ok<$Success> { }
    }

    /**
     * A primitive {@code boolean} specialization of {@link Result}.
     */
    sealed interface Boolean permits Err, Boolean.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code boolean} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        boolean okBoolean();

        /**
         * Returns the {@code boolean} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default boolean orElse(boolean fallback) {
            return okBoolean();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Boolean} result.
         * @param okBoolean the success value
         */
        record Ok(boolean okBoolean) implements Boolean, Result.Ok<java.lang.Boolean> {
            /**
             * A successful {@code true} result.
             */
            public static final Boolean.Ok TRUE = new Boolean.Ok(true);
            /**
             * A successful {@code false} result.
             */
            public static final Boolean.Ok FALSE = new Boolean.Ok(false);

            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Boolean ok() {
                return okBoolean;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code byte} specialization of {@link Result}.
     */
    sealed interface Byte permits Err, Byte.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code byte} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        byte okByte();

        /**
         * Returns the {@code byte} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default byte orElse(byte fallback) {
            return okByte();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Byte} result.
         * @param okByte the success value
         */
        record Ok(byte okByte) implements Byte, Result.Ok<java.lang.Byte> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Byte ok() {
                return okByte;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code short} specialization of {@link Result}.
     */
    sealed interface Short permits Err, Short.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code short} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        short okShort();

        /**
         * Returns the {@code short} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default short orElse(short fallback) {
            return okShort();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Short} result.
         * @param okShort the success value
         */
        record Ok(short okShort) implements Short, Result.Ok<java.lang.Short> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Short ok() {
                return okShort;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code char} specialization of {@link Result}.
     */
    sealed interface Char permits Err, Char.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code char} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        char okChar();

        /**
         * Returns the {@code char} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default char orElse(char fallback) {
            return okChar();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Char} result.
         * @param okChar the success value
         */
        record Ok(char okChar) implements Char, Result.Ok<Character> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull Character ok() {
                return okChar;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code int} specialization of {@link Result}.
     */
    sealed interface Int permits Err, Int.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code int} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        int okInt();

        /**
         * Returns the {@code int} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default int orElse(int fallback) {
            return okInt();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Int} result.
         * @param okInt the success value
         */
        record Ok(int okInt) implements Int, Result.Ok<Integer> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull Integer ok() {
                return okInt;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code long} specialization of {@link Result}.
     */
    sealed interface Long permits Err, Long.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code long} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        long okLong();

        /**
         * Returns the {@code long} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default long orElse(long fallback) {
            return okLong();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Long} result.
         * @param okLong the success value
         */
        record Ok(long okLong) implements Long, Result.Ok<java.lang.Long> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Long ok() {
                return okLong;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code float} specialization of {@link Result}.
     */
    sealed interface Float permits Err, Float.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code float} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        float okFloat();

        /**
         * Returns the {@code float} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default float orElse(float fallback) {
            return okFloat();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Float} result.
         * @param okFloat the success value
         */
        record Ok(float okFloat) implements Float, Result.Ok<java.lang.Float> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Float ok() {
                return okFloat;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A primitive {@code double} specialization of {@link Result}.
     */
    sealed interface Double permits Err, Double.Ok {
        /**
         * Returns whether this result is {@link Ok}.
         * @return {@code true} if ok
         */
        @Contract(pure = true)
        default boolean isOk() {
            return true;
        }

        /**
         * Returns whether this result is {@link Err}.
         * @return {@code true} if an error
         */
        @Contract(pure = true)
        default boolean isErr() {
            return false;
        }

        /**
         * Returns the {@code double} value, or throws {@link IllegalStateException} if this is {@link Err}.
         * @return the success value
         * @throws IllegalStateException if this is {@link Err}
         */
        @Contract(pure = true)
        double okDouble();

        /**
         * Returns the {@code double} value, or {@code fallback} if this is {@link Err}.
         * @param fallback the value to return on error
         * @return the success value, or the fallback
         */
        @Contract(pure = true)
        default double orElse(double fallback) {
            return okDouble();
        }

        /**
         * Returns the error if this is {@link Err}, or {@code null} if ok.
         * @return the error, or {@code null}
         */
        @Contract(pure = true)
        default @Nullable Throwable err() {
            return null;
        }

        /**
         * Runs the action with the error if this is {@link Err}.
         * @param action the action to run
         */
        default void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }

        /**
         * A successful {@link Double} result.
         * @param okDouble the success value
         */
        record Ok(double okDouble) implements Double, Result.Ok<java.lang.Double> {
            @Override
            public boolean isOk() {
                return true;
            }

            @Override
            public boolean isErr() {
                return false;
            }

            @Override
            public @NotNull java.lang.Double ok() {
                return okDouble;
            }

            @Override
            public @Nullable Throwable err() {
                return null;
            }

            @Override
            public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) { }
        }
    }

    /**
     * A failed result holding a {@link Throwable}.
     * @param <$Success> the success type when used as a {@link Result}
     * @param err the error
     */
    record Err<$Success>(@NotNull Throwable err) implements Result<$Success>, Boolean, Byte, Short, Char, Int, Long, Float, Double {
        /**
         * Creates an error result.
         * @throws NullPointerException if {@code err} is {@code null}
         */
        public Err {
            Objects.requireNonNull(err, "Error must not be null");
        }

        @Override
        public boolean isOk() {
            return false;
        }

        @Override
        public boolean isErr() {
            return true;
        }

        @Override
        public $Success ok() {
            throw notOk();
        }

        @Override
        public $Success orElse($Success fallback) {
            return fallback;
        }

        @Override
        public $Success orElseGet(@NotNull Supplier<? extends $Success> fallback) {
            return fallback.get();
        }

        @Override
        public void ifOk(@NotNull Consumer<? super $Success> action) { }

        @Override
        public void ifErr(@NotNull Consumer<? super @NotNull Throwable> action) {
            action.accept(err);
        }

        @Override
        @SuppressWarnings("unchecked")
        public <$Mapped> @NotNull Result<$Mapped> map(@NotNull Function<? super $Success, ? extends $Mapped> mapper) {
            return (Result<$Mapped>) this;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <$Mapped> @NotNull Result<$Mapped> flatMap(@NotNull Function<? super $Success, ? extends @NotNull Result<$Mapped>> mapper) {
            return (Result<$Mapped>) this;
        }

        @Override
        public @NotNull Optional<$Success> toOptional() {
            return Optional.empty();
        }

        @Override
        public boolean okBoolean() {
            throw notOk();
        }

        @Override
        public boolean orElse(boolean fallback) {
            return fallback;
        }

        @Override
        public byte okByte() {
            throw notOk();
        }

        @Override
        public byte orElse(byte fallback) {
            return fallback;
        }

        @Override
        public short okShort() {
            throw notOk();
        }

        @Override
        public short orElse(short fallback) {
            return fallback;
        }

        @Override
        public char okChar() {
            throw notOk();
        }

        @Override
        public char orElse(char fallback) {
            return fallback;
        }

        @Override
        public int okInt() {
            throw notOk();
        }

        @Override
        public int orElse(int fallback) {
            return fallback;
        }

        @Override
        public long okLong() {
            throw notOk();
        }

        @Override
        public long orElse(long fallback) {
            return fallback;
        }

        @Override
        public float okFloat() {
            throw notOk();
        }

        @Override
        public float orElse(float fallback) {
            return fallback;
        }

        @Override
        public double okDouble() {
            throw notOk();
        }

        @Override
        public double orElse(double fallback) {
            return fallback;
        }

        private IllegalStateException notOk() {
            return new IllegalStateException("Not an ok result", err);
        }
    }
}

