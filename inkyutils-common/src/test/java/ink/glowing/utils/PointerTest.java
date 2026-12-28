package ink.glowing.utils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class PointerTest {
    private static Stream<Arguments> interningData() {
        return Stream.of(
                arguments("actor", "ACTOR", "actor", "other"),
                arguments("Hello", "hELLO", "hello", "world"),
                arguments("ı", "I", "i", "a")
        );
    }

    @ParameterizedTest
    @MethodSource("interningData")
    void interning(String key, String equalKey, String expectedKey, String otherKey) {
        Pointer first = Pointer.of(key);
        Pointer second = Pointer.of(equalKey);
        assertSame(first, second);
        assertEquals(expectedKey, first.key());
        assertEquals(expectedKey, first.toString());
        assertNotSame(first, Pointer.of(otherKey));
    }
}
