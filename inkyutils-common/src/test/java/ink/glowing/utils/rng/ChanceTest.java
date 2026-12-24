package ink.glowing.utils.rng;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class ChanceTest {
    @Test
    public void testOf() {
        assertEquals(Chance.Constant.NEVER, Chance.of(-1));
        assertEquals(Chance.Constant.NEVER, Chance.of(0));
        assertEquals(Chance.Constant.NEVER, Chance.of(Double.NaN));
        assertEquals(Chance.Constant.COIN_FLIP, Chance.of(0.5));
        assertEquals(Chance.Constant.ALWAYS, Chance.of(1));
        assertEquals(Chance.Constant.ALWAYS, Chance.of(2));
        assertEquals(new Chance.Straight(0.25), Chance.of(0.25));
        assertEquals(new Chance.Straight(0.25), Chance.ofPercent(25));
    }

    private static Stream<Arguments> parseData() {
        return Stream.of(
                arguments("0", Chance.Constant.NEVER),
                arguments("0%", Chance.Constant.NEVER),
                arguments("-1", Chance.Constant.NEVER),
                arguments("-50%", Chance.Constant.NEVER),
                arguments("0.5", Chance.Constant.COIN_FLIP),
                arguments("50%", Chance.Constant.COIN_FLIP),
                arguments("1", Chance.Constant.ALWAYS),
                arguments("100%", Chance.Constant.ALWAYS),
                arguments("2", Chance.Constant.ALWAYS),
                arguments("150%", Chance.Constant.ALWAYS),
                arguments("0.25", new Chance.Straight(0.25)),
                arguments("25%", new Chance.Straight(0.25)),
                arguments("12.5%", new Chance.Straight(0.125)),
                arguments("1e-2", new Chance.Straight(0.01))
        );
    }

    @ParameterizedTest
    @MethodSource("parseData")
    public void testParse(String input, Chance expected) {
        assertEquals(expected, Chance.parse(input));
        assertEquals(expected, Chance.parseStrict(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "%", "50%%", "%50", "50% ", "abc", "abc%", "NaN", "NaN%"})
    public void testParseInvalid(String input) {
        assertEquals(Chance.Constant.NEVER, Chance.parse(input));
        assertThrows(IllegalArgumentException.class, () -> Chance.parseStrict(input));
    }
}
