package ink.glowing.utils.time;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalUnit;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class DurationUtilsTest {
    static Stream<Arguments> parseData() {
        return Stream.of(
                arguments("5",Duration.ofSeconds(5)),
                arguments("5s", Duration.ofSeconds(5)),
                arguments("5ms", Duration.ofMillis(5)),
                arguments("1m", Duration.ofMinutes(1)),
                arguments("2h", Duration.ofHours(2)),
                arguments("1d", Duration.ofDays(1)),
                arguments("1h 30m", Duration.ofMinutes(90)),
                arguments("  1m   30s ", Duration.ofSeconds(90)),
                arguments("-1s", Duration.ofSeconds(-1)),
                arguments("-1h -30m", Duration.ofMinutes(-90)),
                arguments("1h -30m", Duration.ofMinutes(30)),
                // Arabic 7d, Devanagari 5h, Gurmukhi 3m, Thai 5s
                arguments("٧d ५h ੩m ๕s", Duration.ofDays(7).plusHours(5).plusMinutes(3).plusSeconds(5))
        );
    }

    @ParameterizedTest
    @MethodSource("parseData")
    public void testParse(String input, Duration expected) {
        assertEquals(expected, DurationUtils.parseDurationStrict(input));
        assertEquals(Optional.of(expected), DurationUtils.parseDuration(input));
    }

    @Test
    public void testCustomUnits() {
        Map<String, TemporalUnit> units = Map.of("sec", ChronoUnit.SECONDS, "min", ChronoUnit.MINUTES, "", ChronoUnit.HOURS);
        assertEquals(
                Duration.ofHours(1).plus(Duration.ofMinutes(1)).plus(Duration.ofSeconds(30)),
                DurationUtils.parseDurationStrict("1 1min 30sec", units::get)
        );
        assertThrows(IllegalArgumentException.class, () -> DurationUtils.parseDurationStrict("1m", units::get));
    }

    @ParameterizedTest
    @ValueSource(strings = {"s", "-", "--1s", "- 1s", "1.5s", "1x", "1 x", "1sm"})
    public void testParseInvalid(String input) {
        assertThrows(IllegalArgumentException.class, () -> DurationUtils.parseDurationStrict(input));
        assertTrue(DurationUtils.parseDuration(input).isEmpty());
    }

    static Stream<Arguments> serializeData() {
        return Stream.of(
                arguments(Duration.ZERO, "0"),
                arguments(Duration.ofMinutes(90), "1h 30m"),
                arguments(Duration.ofDays(1).plusSeconds(5).plusNanos(7), "1d 5s 7ns"),
                arguments(Duration.ofMillis(-1500), "-1s -500ms"),
                arguments(DurationUtils.MIN_DURATION, DurationUtils.serializeDuration(DurationUtils.SAFE_MIN_DURATION))
        );
    }

    @ParameterizedTest
    @MethodSource("serializeData")
    public void testSerialize(Duration input, String expected) {
        assertEquals(expected, DurationUtils.serializeDuration(input));
    }
}
