package ink.glowing.utils.num;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class NumberUtilsTest {
    private static Stream<Arguments> parseNumberData() {
        return Stream.of(
                arguments("12", 12),
                arguments("-12", -12),
                arguments("+7", 7),
                arguments("9999999999", 9999999999L),
                arguments("-2147483648", Integer.MIN_VALUE),
                arguments("2147483648", 2147483648L),
                arguments("-9223372036854775808", Long.MIN_VALUE),
                arguments("-9223372036854775809", -9223372036854775809.0),
                arguments("9223372036854775807", Long.MAX_VALUE),
                arguments("9223372036854775808", 9223372036854775808.0),
                arguments("99999999999999999999", 1e20),
                arguments("00000000000000000000000000001", 1),
                arguments("6.5", 6.5),
                arguments(".5", 0.5),
                arguments("-.5", -0.5),
                arguments("+.5", 0.5),
                arguments("1.", 1.0),
                arguments("-1.", -1.0),
                arguments("1e3", 1000.0),
                arguments("1e+3", 1000.0),
                arguments("1.e3", 1000.0),
                arguments(".5e-2", 0.005),
                arguments("-1.5E-3", -0.0015),
                arguments("1e999", Double.POSITIVE_INFINITY),
                arguments("1e99999999999999999999", Double.POSITIVE_INFINITY)
        );
    }

    @ParameterizedTest
    @MethodSource("parseNumberData")
    public void testParseNumber(String input, Number expected) {
        assertEquals(Optional.of(expected), NumberUtils.parseNumber(input));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "+", "-", ".", "+.", "-.", "e", ".e3", "1e", "1e+", "1e-", " 1", "1 ",
            "1-", "1+2", "1-2", "--1", "+-1", "1..2", "1.2.3", "1e3e", "1e3.5",
            "2026-12-15", "99999999999999999999a", "٥", "٥.5", "-٥",
            "NaN", "Infinity", "0x10", "1L", "1f", "1,5", "abc"
    })
    public void testParseNumberInvalid(String input) {
        assertTrue(NumberUtils.parseNumber(input).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 0.0, 0",
            "0, -0.0, 0",
            "5, 5.0, 0",
            "1, 0.5, 1",
            "0, 0.5, -1",
            "0, -0.5, 1",
            "-1, -0.5, -1",
            "9007199254740992, 9007199254740992.0, 0",
            "9007199254740993, 9007199254740992.0, 1",
            "9007199254740991, 9007199254740992.0, -1",
            "9223372036854775807, 9.223372036854775807E18, -1",
            "-9223372036854775808, -9.223372036854775808E18, 0",
            "-9223372036854775808, -Infinity, 1",
            "9223372036854775807, Infinity, -1",
            "0, NaN, -1",
            "9223372036854775807, NaN, -1"
    })
    public void testCompare(long tested, double against, int expected) {
        assertEquals(expected, Integer.signum(NumberUtils.compare(tested, against)));
    }

    @ParameterizedTest
    @CsvSource({
            "1.0, 1.0, 0.0, true",
            "0.0, -0.0, 0.0, true",
            "0.0, -0.0, -1.0, true",
            "1.0, 1.5, 0.5, true",
            "1.0, 1.5, 0.49, false",
            "1.0, 1.0, -0.5, true",
            "1.0, 1.1, -0.5, false",
            "1.0, 1.0, NaN, true",
            "1.0, 1.1, NaN, false",
            "Infinity, Infinity, 0.0, true",
            "-Infinity, -Infinity, 0.0, true",
            "Infinity, -Infinity, 1.0, false",
            "Infinity, 1.0, 1e300, false",
            "Infinity, 1.0, Infinity, true",
            "NaN, NaN, 1.0, false",
            "NaN, 1.0, 1.0, false",
            "1.0, NaN, Infinity, false"
    })
    public void testFuzzyEquals(double a, double b, double epsilon, boolean expected) {
        assertEquals(expected, NumberUtils.fuzzyEquals(a, b, epsilon));
        assertEquals(expected, NumberUtils.fuzzyEquals(b, a, epsilon));
    }
}
