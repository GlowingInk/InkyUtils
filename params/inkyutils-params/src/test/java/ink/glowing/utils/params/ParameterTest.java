package ink.glowing.utils.params;

import ink.glowing.utils.Pointer;
import ink.glowing.utils.bool.TriState;
import it.unimi.dsi.fastutil.ints.IntObjectPair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static ink.glowing.utils.params.Parameter.parseMap;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@SuppressWarnings("OptionalGetWithoutIsPresent")
public class ParameterTest {
    public static Stream<Arguments> parseData() {
        return Stream.of(
                arguments(
                        "simple:value",
                        "simple:value"
                ),
                arguments(
                        "first:value second:value",
                        "first:value second:value"
                ),
                arguments(
                        "escaping:\\'\\ space!",
                        "escaping:'\\' space!'"
                ),
                arguments(
                        "list:['of' 'values']",
                        "list:[of values]"
                ),
                arguments(
                        "brackets:'a{b}[c]'",
                        "brackets:'a{b}[c]'"
                ),
                arguments(
                        "mixed:'it\\'s [x]'",
                        "mixed:'it\\'s [x]'"
                ),
                arguments(
                        "tab:'a\tb'",
                        "tab:'a\tb'"
                ),
                arguments(
                        "empty:''",
                        "empty:''"
                ),
                arguments(
                        "colon:'a:b'",
                        "colon:'a:b'"
                ),
                arguments(
                        "'a:b':value",
                        "'a:b':value"
                ),
                arguments(
                        "nul:a\0b",
                        "nul:a\0b"
                ),
                arguments(
                        "<!lead> gap:[a <? not set> b <!c ] \\> d>] drop:<?> one:{x:<?>} lit:'<?>' no:<> k:<!c> v",
                        "gap:[a <?> b] one:{} lit:'<?>' no:<> k:v"
                )
        );
    }

    @ParameterizedTest
    @MethodSource("parseData")
    public void parseTest(String input, String expected) {
        String result = parseMap(input).serialize(true);
        assertEquals(
                expected,
                result
        );
        assertEquals(
                expected,
                parseMap(result).serialize(true),
                "Double-parsing input lead to another result"
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"k:\\", "k:'unterminated", "k:[a", "k:'x'y", "k", "a :b", "'a' :b", "k:a :b", "k:'a' :b"})
    public void malformedTest(String input) {
        assertThrows(IllegalArgumentException.class, () -> Parameter.parseMapStrict(input));
        assertDoesNotThrow(() -> parseMap(input).serialize(true));
        assertEquals("a", parseMap("k:[a").get("k").get(0).textValue());
        assertEquals("unterminated", parseMap("k:'unterminated").get("k").textValue());
        assertTrue(parseMap("k:x y").get("y").isPlain());
        assertEquals("b", parseMap("}a:b ]c}").get("a").textValue());
        assertEquals(2, Parameter.parseList("a ] b").count());
        assertEquals("a\\", Parameter.parseList("a\\").get(0).raw());
    }

    @Test
    public void rawTest() {
        String input = "  k:[a 'b c'  d\\ e ] j:{x:'y z' w:v} q:'quoted' s:esc\\'d n:a:b:c z:[]  ";
        Parameter params = parseMap(input);

        assertEquals(input, params.raw());
        assertEquals("[a 'b c'  d\\ e ]", params.get("k").raw());
        assertEquals("a", params.get("k").get(0).raw());
        assertEquals("'b c'", params.get("k").get(1).raw());
        assertEquals("d\\ e", params.get("k").get(2).raw());
        assertEquals("{x:'y z' w:v}", params.get("j").raw());
        assertEquals("'y z'", params.get("j").get("x").raw());
        assertEquals("v", params.get("j").get("w").raw());
        assertEquals("'quoted'", params.get("q").raw());
        assertEquals("esc\\'d", params.get("s").raw());
        assertEquals("a:b:c", params.get("n").raw());
        assertEquals("[]", params.get("z").raw());
        assertEquals("a\0b", Parameter.parseList("a\0b").get(0).raw());

        Parameter escaped = params.get("s");
        assertEquals("esc'd", escaped.textValue());
    }

    @Test
    public void plainTextValueTest() {
        Parameter params = parseMap("q:'quoted' s:esc\\'d b:bare e:'' i:007 d:0.00000 y:True n:'42' x:1-2");

        assertEquals("quoted", params.get("q").textValue());
        assertEquals("esc'd", params.get("s").textValue());
        assertEquals("bare", params.get("b").textValue());
        assertEquals("", params.get("e").textValue());

        // Typed values keep the original text
        assertEquals("007", params.get("i").textValue());
        assertEquals(7, params.get("i").asInt().getAsInt());
        assertEquals("0.00000", params.get("d").textValue());
        assertEquals(0.0, params.get("d").asDouble().getAsDouble());
        assertEquals("True", params.get("y").textValue());
        assertEquals(TriState.TRUE, params.get("y").asTriState());
        assertEquals("n:42 x:1-2", parseMap("n:'42' x:1-2").serialize(true));
    }

    @Test
    public void compoundTextValueTest() {
        Parameter params = parseMap("k:[a\\ b 'c d'] j:{x:esc\\'d} e:[]");

        assertEquals("k:[a b 'c d'] j:{x:esc'd} e:[]", params.textValue());
        assertEquals("[a b 'c d']", params.get("k").textValue());
        assertEquals("{x:esc'd}", params.get("j").textValue());
        assertEquals("[]", params.get("e").textValue());

        // The raw and serialized forms are unaffected
        assertEquals("[a\\ b 'c d']", params.get("k").raw());
        assertEquals("['a b' 'c d']", params.get("k").serialize(false));
    }

    @Test
    public void unescapeTest() {
        assertEquals("a b", Parameter.unescape("a\\ b"));
        assertEquals("it's", Parameter.unescape("it\\'s"));
        assertEquals("a\\b", Parameter.unescape("a\\\\b"));
        assertEquals("plain", Parameter.unescape("plain"));
        assertEquals("[a b 'c']", Parameter.unescape("[a\\ b 'c']"));
    }

    @Test
    public void rawOfBuiltParameterTest() {
        assertEquals("'a b'", Parameter.ofValue("a b").raw());
        assertEquals("a", Parameter.ofValue("a").raw());

        Parameter number = Parameter.ofValue(5);
        assertEquals("5", number.raw());
        assertEquals(parseMap("k:5").get("k"), number);
        assertEquals(5, number.asInt().getAsInt());
        assertTrue(parseMap("k:x").get("k").asInt().isEmpty());
        assertEquals(TriState.TRUE, Parameter.ofValue(true).asTriState());
        assertEquals(Optional.of(TimeUnit.DAYS), Parameter.ofValue(TimeUnit.DAYS).asEnum(TimeUnit.class));

        assertEquals("", Parameter.ofValue((Number) null).textValue());
        assertEquals(3, Parameter.ofValue((Number) (byte) 3).asInt().getAsInt());
        assertEquals(7, Parameter.ofValue((Number) (short) 7).asInt().getAsInt());
        assertEquals(42, Parameter.ofValue(Integer.valueOf(42)).asInt().getAsInt());
        assertEquals(9999999999L, Parameter.ofValue(Long.valueOf(9999999999L)).asLong().getAsLong());
        assertEquals(0.5, Parameter.ofValue(Float.valueOf(0.5f)).asDouble().getAsDouble());
        assertEquals(1.5, Parameter.ofValue(Double.valueOf(1.5)).asDouble().getAsDouble());
        assertEquals(42, Parameter.ofValue(BigInteger.valueOf(42)).asInt().getAsInt());
        assertEquals(1L << 40, Parameter.ofValue(BigInteger.valueOf(1L << 40)).asLong().getAsLong());
        assertEquals("99999999999999999999999999", Parameter.ofValue(new BigInteger("99999999999999999999999999")).textValue());
        assertEquals("12.340", Parameter.ofValue(new BigDecimal("12.340")).textValue());
        assertEquals(5, Parameter.ofValue(new AtomicInteger(5)).asInt().getAsInt());
    }

    @Test
    public void nestingLimitTest() {
        int limit = Parameter.MAX_DEPTH;
        assertEquals(1, Parameter.parseList("[".repeat(limit - 1) + "]".repeat(limit - 1)).count());
        assertThrows(IllegalArgumentException.class, () -> Parameter.parseListStrict("[".repeat(limit + 1) + "]".repeat(limit + 1)));
        assertThrows(IllegalArgumentException.class, () -> Parameter.parseListStrict("[".repeat(100_000)));
        assertThrows(IllegalArgumentException.class, () -> Parameter.parseMapStrict("a:".repeat(limit + 1) + "b"));
        assertEquals(2, Parameter.parseList("[".repeat(limit + 1) + "]".repeat(limit + 1) + " x").count());
        assertEquals(1, Parameter.parseList("[".repeat(100_000)).count());
        assertTrue(Parameter.parseMap("a:".repeat(limit + 1) + "b").isMap());
    }

    @Test
    public void missingTest() {
        Parameter params = parseMap("k:[a b] p:v e:''");
        Parameter missing = Parameter.missing();

        assertSame(missing, params.get("nope"));
        assertSame(missing, params.get("k").get(5));
        assertSame(missing, params.get("k").get("x"));
        assertSame(missing, params.get("p").get(1));
        assertSame(missing, missing.get("deeper").get(0));
        assertFalse(params.get("e").isMissing(), "Empty plain is not missing");
        assertEquals(7, params.get("nope").asInt(7));
        assertEquals(8, params.get("nope").asInt(() -> 8));

        assertEquals(0, missing.count());
        assertEquals("", missing.raw());
        assertEquals("<?>", missing.serialize(true));
        assertSame(missing, Parameter.parseList("a <?>").get(1));
        assertEquals("<?>", Parameter.parseList("'<?>'").get(0).textValue());
        assertTrue(missing.matches(missing));
        assertFalse(missing.matches(Parameter.ofValue("")));
        assertFalse(Parameter.ofValue("").matches(missing));
    }

    @Test
    public void findTest() {
        Parameter params = parseMap("k:[a b] e:''");

        assertTrue(params.isMap() && !params.isList());
        assertEquals(List.of("k", "e"), List.copyOf(params.keys()));
        Map<String, Parameter> keyed = new LinkedHashMap<>();
        params.forKeyed(keyed::put);
        assertEquals(List.of("k", "e"), List.copyOf(keyed.keySet()));
        assertSame(params.get("k"), keyed.get("k"));
        List<String> indexed = new ArrayList<>();
        params.get("k").forIndexed((index, value) -> indexed.add(index + value.textValue()));
        assertEquals(List.of("0a", "1b"), indexed);
        assertTrue(params.get("k").isList() && !params.get("k").isMap());
        assertTrue(params.get("e").isPlain() && !params.isPlain() && !params.get("k").isPlain() && !params.get("nope").isPlain());
        assertEquals("a", params.find("k").orElseThrow().get(0).textValue());
        assertEquals("", params.find("e").orElseThrow().textValue(), "Empty plain is present");
        assertTrue(params.find("nope").isEmpty());
        assertEquals("b", params.get("k").find(1).orElseThrow().textValue());
        assertTrue(params.get("k").find(2).isEmpty());
        assertEquals("b", params.getText(Parameter.Path.parse("k.1")));
        assertEquals("a", params.getText(Parameter.Path.parse("k/0", '/')));
        assertTrue(params.find(Parameter.Path.parse("k.2")).isEmpty());
        assertSame(params, params.get(Parameter.Path.THIS));
        assertSame(Parameter.Path.EMPTY, Parameter.Path.parse(""));
        assertTrue(params.get(Parameter.Path.EMPTY).isMissing());
        assertEquals("v", parseMap("'':v").getText(Parameter.Path.parse("")));
        assertEquals(
                new PathImpl.Chain(List.of(new PathImpl.Key("a"), new PathImpl.Index(0), new PathImpl.Key("007"), new PathImpl.Key("e'f"), new PathImpl.Key("g.h"), new PathImpl.Key("it's"), Parameter.Path.EMPTY)),
                Parameter.Path.parse("a.0.007.e\\'f.g\\.h.it's.")
        );
        assertEquals(new PathImpl.Index(12), Parameter.Path.parse("12"));
        assertEquals(new PathImpl.Key("-1"), Parameter.Path.parse("-1"));
        assertEquals(new PathImpl.Key("1234567890"), Parameter.Path.parse("1234567890"));
    }

    @Test
    public void absentSkippedInOfTest() {
        Parameter a = Parameter.ofValue("a");
        Parameter missing = Parameter.missing();

        Parameter listed = Parameter.ofList(Arrays.asList(missing, a, null));
        assertEquals(1, listed.count());
        assertSame(a, listed.get(0));
        assertEquals(0, Parameter.ofList(Collections.singletonList(null)).count());

        Map<String, Parameter> map = new LinkedHashMap<>();
        map.put("x", missing);
        map.put("y", a);
        map.put("z", null);
        Parameter mapped = Parameter.ofMap(map);
        assertEquals(1, mapped.count());
        assertSame(a, mapped.get("y"));
        assertSame(missing, mapped.get("x"));
        assertEquals(0, Parameter.ofMap(Collections.singletonMap("x", null)).count());
    }

    @Test
    public void duplicateKeysTest() {
        assertEquals("a:2", parseMap("a:1 A:2").serialize(true));
    }

    @Test
    public void mappedOfTest() {
        Map<String, Parameter> entries = new LinkedHashMap<>();
        for (String key : List.of("one", "two", "three", "four", "five", "six")) {
            entries.put(key, Parameter.ofValue(key));
        }
        Parameter params = Parameter.ofMap(entries);

        assertEquals("one:one two:two three:three four:four five:five six:six", params.serialize(true));
        assertEquals("three", params.get("THREE").textValue());
    }

    @Test
    public void withTest() {
        Parameter list = Parameter.parseList("a b c");
        Parameter map = parseMap("A:1 b:2");
        Parameter x = Parameter.ofValue("x");

        assertEquals("[a x c]", list.with(1, x).serialize(false));
        assertEquals("[a b c <?> x]", list.with(4, x).serialize(false));
        assertEquals("[x b c x]", list.with(List.of(IntObjectPair.of(0, x), IntObjectPair.of(3, x))).serialize(false));
        assertEquals("[x a b x c <?> x]", list.withInsert(List.of(IntObjectPair.of(0, x), IntObjectPair.of(2, x), IntObjectPair.of(4, x))).serialize(false));
        assertEquals("[a x b c]", list.withInsert(1, x).serialize(false));
        assertEquals("[a b c <?> x]", list.withInsert(4, x).serialize(false));

        assertEquals("{A:x b:2}", map.with("a", x).serialize(false));
        assertEquals("{A:1}", map.with("B", null).serialize(false));
        assertEquals("{A:1 b:2 c:x}", map.with(Map.of("c", x)).serialize(false));

        assertSame(list, list.with(1, list.get(1)));
        assertSame(list, list.with("k", x));
        assertSame(map, map.with(0, x));
        assertSame(map, map.withInsert(0, x));
        assertSame(list, list.withInsert(1, null));
    }

    @Test
    public void editorTest() {
        Parameter list = Parameter.parseList("a b c");
        Parameter map = parseMap("A:1 b:2");
        Parameter x = Parameter.ofValue("x");

        assertEquals("[x b c]", list.editList().insert(1, x).remove(0).finish().serialize(false));
        assertEquals("[a <?> c]", list.editList().set(1, Parameter.missing()).finish().serialize(false));
        assertEquals("{A:x}", map.editMap().put("a", x).remove("B").finish().serialize(false));

        assertSame(list, list.editList().finish());
        assertSame(map, map.editList().add(x).finish());

        ParameterEditor.OfList editor = list.editList();
        editor.finish();
        assertThrows(IllegalStateException.class, () -> editor.add(x));
    }

    @Test
    public void equalsTest() {
        Parameter first = parseMap("k:[a 'b c'] j:{x:y}");
        Parameter same = parseMap( "k:[a 'b c'] j:{x:y}");

        assertEquals(first, same);
        assertEquals(first.hashCode(), same.hashCode());
        assertEquals(first.get("k"), same.get("k"));
        assertEquals(first.get("k").hashCode(), same.get("k").hashCode());

        // Different raw values are not equal, even if they hold the same values
        assertNotEquals(first, parseMap("k:[a  'b c'] j:{x:y}"));
        assertNotEquals(parseMap("k:a").get("k"), parseMap("k:'a'").get("k"));

        // Different kinds are not equal
        assertNotEquals(parseMap("k:a").get("k"), Parameter.parseList("a"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "k:a                | k:a                   | true",
            "k:a                | k:'a'                 | true",
            "k:a\\ b            | k:'a b'               | true",
            "k:a                | K:a                   | true",
            "k:a                | k:b                   | false",
            "k:a                | k:A                   | false",
            "k:a                | j:a                   | false",
            "k:a j:b            | j:b k:a               | true",
            "k:a j:b            | k:a                   | false",
            "k:{x:1 y:2}        | k:{y:2 x:1}           | true",
            "k:{x:1 y:2}        | k:{y:2 x:3}           | false",
            "k:[a b]            | k:[a  b]              | true",
            "k:[a b]            | k:[b a]               | false",
            "k:[a b]            | k:[a b c]             | false",
            "k:[a {x:1 y:2}]    | k:[a {y:2 x:1}]       | true",
            "k:a                | k:[a]                 | false",
            "k:[a]              | k:{0:a}               | false"
    })
    public void matchesTest(String left, String right, boolean expected) {
        assertEquals(expected, parseMap(left).matches(parseMap(right)));
        assertEquals(expected, parseMap(right).matches(parseMap(left)), "matches must be symmetric");
    }

    @Test
    public void pointeredTest() {
        Parameter source = parseMap("Host:eu.example.com Ports:[25565 25566] Nested:{Flag:true} 0:zero");
        PointeredParameter pointered = source.toPointered();

        Pointer host = Pointer.of("host");
        Pointer ports = Pointer.of("PORTS");
        Pointer nested = Pointer.of("nested");
        Pointer flag = Pointer.of("FLAG");
        Pointer missing = Pointer.of("missing");

        assertSame(source, pointered.asParameter());
        assertTrue(pointered.isMap());
        assertEquals(4, pointered.count());
        assertEquals(
                List.of(host, ports, nested, Pointer.of("0")),
                List.copyOf(pointered.keys())
        );

        assertEquals("eu.example.com", pointered.getText(host));
        assertTrue(pointered.contains(host));
        assertTrue(pointered.find(host).isPresent());
        assertEquals("zero", pointered.get(0).textValue());

        PointeredParameter portList = pointered.get(ports);
        assertTrue(portList.isList());
        assertEquals(25565, portList.get(0).asInt().getAsInt());
        assertEquals(25566, portList.get(Pointer.of("1")).asInt().getAsInt());
        assertEquals(List.of(Pointer.of("0"), Pointer.of("1")), List.copyOf(portList.keys()));

        assertEquals(TriState.TRUE, pointered.get(nested).get(flag).asTriState());

        PointeredParameter absent = pointered.get(missing);
        assertTrue(absent.isMissing());
        assertFalse(pointered.contains(missing));
        assertTrue(pointered.find(missing).isEmpty());
        assertSame(absent, absent.get(host));
        assertSame(absent, Parameter.missing().toPointered());
        assertEquals(Set.of(), absent.keys());
        assertEquals(0, absent.count());

        PointeredParameter plain = Parameter.ofValue(42).toPointered();
        assertTrue(plain.isPlain());
        assertEquals(42, plain.asInt().getAsInt());
        assertSame(plain, plain.get(0));
        assertSame(plain, plain.get(Pointer.of("0")));
        assertEquals(Set.of(Pointer.of("0")), plain.keys());

        List<Pointer> seenKeys = new ArrayList<>();
        pointered.forKeyed((k, _) -> seenKeys.add(k));
        assertEquals(List.of(host, ports, nested, Pointer.of("0")), seenKeys);

        List<Integer> seenPorts = new ArrayList<>();
        portList.forIndexed((_, p) -> seenPorts.add(p.asInt().getAsInt()));
        assertEquals(List.of(25565, 25566), seenPorts);

        assertEquals(pointered, source.toPointered());
        assertEquals(pointered.hashCode(), source.toPointered().hashCode());
        assertTrue(pointered.matches(source.toPointered()));
        assertEquals(source.serialize(true), pointered.serialize(true));
        assertEquals(source.raw(), pointered.raw());
    }

    @Test
    public void pointeredEmptyTest() {
        PointeredParameter emptyMap = Parameter.ofMap().toPointered();
        assertSame(emptyMap, Parameter.ofMap().toPointered());
        assertTrue(emptyMap.isMap());
        assertEquals(0, emptyMap.count());
        assertEquals(Set.of(), emptyMap.keys());

        PointeredParameter emptyList = Parameter.ofList().toPointered();
        assertSame(emptyList, Parameter.ofList().toPointered());
        assertTrue(emptyList.isList());
        assertEquals(0, emptyList.count());
        assertEquals(Set.of(), emptyList.keys());

        PointeredParameter map = parseMap("a:1 b:2").toPointered();
        assertEquals("2", map.getText(Pointer.of("B")));
        assertEquals("1", map.getText(Pointer.of("A")));
        assertSame(Parameter.missing().toPointered(), map.get(Pointer.of("missing")));
    }

    // @Test
    public void manualTesting() {
        String[] examples = {
                "simple:value",
                "simple:'value'",
                "not-a:'{list}'",
                "not-a:\\{list\\}",
                "first:value second:value",
                "escaping:\\'value\\'",
                "spaces:'value with spaces'",
                "spaces:value\\ with\\ spaces",
                "list:[list of values]",
                "list:['list' 'of' 'values']",
                "list:['singleton list']",
                "map:{subkey1:value subkey2:value}",
                "map:{subkey1:['list' 'of' 'values'] subkey2:value}",
                "list:[list with {key:value}]",
                "deep:{a:[1 {b:[2 3]} 4] c:d}"
        };

        for (String ex : examples) {
            IO.println(ex);
            IO.println("========================================");
            var params = parseMap(ex);
            String result = params.serialize(true);
            IO.println("raw  : " + params.raw());
            IO.println("value: " + params.textValue());
            IO.println("tostr: " + result);
            IO.println("parse: " + parseMap(result).serialize(true));
            IO.println();
        }

        IO.println(parseMap("simple:[list of values]").get("simple").textValue());
    }
}
