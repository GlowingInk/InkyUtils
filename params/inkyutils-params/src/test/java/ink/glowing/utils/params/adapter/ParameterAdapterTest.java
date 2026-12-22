package ink.glowing.utils.params.adapter;

import ink.glowing.utils.bool.TriState;
import ink.glowing.utils.params.Parameter;
import ink.glowing.utils.params.Parameterizable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class ParameterAdapterTest {
    private record FakeSection(Map<String, Object> values) { }

    static Stream<Arguments> scalarData() {
        return Stream.of(
                arguments(null, Parameter.missing()),
                arguments("text", Parameter.ofValue("text")),
                arguments(new StringBuilder("sb"), Parameter.ofValue("sb")),
                arguments(true, Parameter.ofValue(true)),
                arguments(TriState.UNSET, Parameter.ofValue(TriState.UNSET)),
                arguments(42, Parameter.ofValue(42)),
                arguments(42L, Parameter.ofValue(42L)),
                arguments((short) 7, Parameter.ofValue(7)),
                arguments((byte) 3, Parameter.ofValue(3)),
                arguments(BigInteger.valueOf(42), Parameter.ofValue(42)),
                arguments(BigInteger.valueOf(1L << 40), Parameter.ofValue(1L << 40)),
                arguments(new BigInteger("99999999999999999999999999"), Parameter.ofValue("99999999999999999999999999")),
                arguments(1.5, Parameter.ofValue(1.5)),
                arguments(Double.NaN, Parameter.ofValue("NaN")),
                arguments(0.5f, Parameter.ofValue(0.5)),
                arguments(Float.POSITIVE_INFINITY, Parameter.ofValue("Infinity")),
                arguments(TimeUnit.SECONDS, Parameter.ofValue(TimeUnit.SECONDS)),
                arguments(Parameter.ofValue("kept"), Parameter.ofValue("kept")),
                arguments((Parameterizable) () -> Parameter.ofValue("custom"), Parameter.ofValue("custom"))
        );
    }

    @ParameterizedTest
    @MethodSource("scalarData")
    void testScalars(Object input, Parameter expected) {
        Parameter adapted = ParameterAdapter.STANDARD.adapt(input);
        assertTrue(expected.matches(adapted));
        assertEquals(expected.isMissing(), adapted.isMissing());
    }

    static Stream<Arguments> arrayData() {
        return Stream.of(
                arguments(new int[]{1, 2, 3}, "[1 2 3]"),
                arguments(new long[]{10L, 20L}, "[10 20]"),
                arguments(new double[]{1.5, Double.NaN}, "[1.5 NaN]"),
                arguments(new float[]{0.5f, Float.NaN}, "[0.5 NaN]"),
                arguments(new boolean[]{true, false}, "[true false]"),
                arguments(new short[]{1, 2}, "[1 2]"),
                arguments(new byte[]{3, 4}, "[3 4]"),
                arguments(new char[]{'a', 'b'}, "[a b]"),
                arguments(new Object[]{"x", 9, null}, "[x 9]"),
                arguments(new int[0], "[]"),
                arguments(new Object[0], "[]")
        );
    }

    @ParameterizedTest
    @MethodSource("arrayData")
    void testArrays(Object array, String expected) {
        assertEquals(expected, ParameterAdapter.STANDARD.adapt(array).serialize(false));
    }

    static Stream<Arguments> ignoredKeysData() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("TYPE", "reactions:teleport");
        source.put("Action", "tp");
        source.put("target", "all");
        return Stream.of(
                arguments((Function<Map<?, ?>, Parameter>) ParameterAdapter.STANDARD::adaptMap, source, 3),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, "type"), source, 2),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, new String[0]), source, 3),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, "type", "action"), source, 1),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, List.of()), source, 3),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, List.of("TYPE")), source, 2),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, List.of("type", "ACTION")), source, 1),
                arguments((Function<Map<?, ?>, Parameter>) m -> ParameterAdapter.STANDARD.adaptMap(m, key -> !key.equals("target")), source, 1)
        );
    }

    @ParameterizedTest
    @MethodSource("ignoredKeysData")
    void testAdaptMapIgnored(Function<Map<?, ?>, Parameter> call, Map<String, Object> source, int expectedCount) {
        Parameter adapted = call.apply(source);
        assertEquals(expectedCount, adapted.count());
        assertEquals("all", adapted.getText("target"));
    }

    @Test
    void testAdaptMap() {
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("TYPE", "reactions:teleport");
        section.put("loc", "world,0,64,0");
        section.put("radius", 5);
        section.put("land", true);
        section.put("offsets", new int[]{1, 2, 3});

        Parameter adapted = ParameterAdapter.STANDARD.adaptMap(section, "type", "action");
        assertTrue(adapted.isMap());
        assertFalse(adapted.contains("type"));
        assertEquals("world,0,64,0", adapted.getText("loc"));
        assertEquals(5, adapted.get("radius").asInt(-1));
        assertTrue(adapted.get("land").asBoolean());
        assertEquals(2, adapted.get("offsets").get(1).asInt(-1));
    }

    @Test
    void testAdaptList() {
        Set<String> set = new LinkedHashSet<>(List.of("first", "second"));
        Parameter list = ParameterAdapter.STANDARD.adaptList(set);
        assertEquals("[first second]", list.serialize(false));
        assertEquals(0, ParameterAdapter.STANDARD.adaptList(List.of()).count());
    }

    @Test
    void testUnwrap() {
        ParameterAdapter adapter = ParameterAdapter.ofUnwrapping(
                obj -> obj instanceof FakeSection(Map<String, Object> values) ? values : obj
        );

        FakeSection root = new FakeSection(Map.of(
                "item", new FakeSection(Map.of("material", "DIAMOND", "amount", 3)),
                "tags", List.of(new FakeSection(Map.of("id", "rare")))
        ));

        Parameter param = adapter.adapt(root);
        assertEquals("DIAMOND", param.get("item").getText("material"));
        assertEquals(3, param.get("item").get("amount").asInt(-1));
        assertEquals("rare", param.get("tags").get(0).getText("id"));
    }
}
