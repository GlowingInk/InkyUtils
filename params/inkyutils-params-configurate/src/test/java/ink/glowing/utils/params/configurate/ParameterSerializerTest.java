package ink.glowing.utils.params.configurate;

import ink.glowing.utils.params.Parameter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ParameterSerializerTest {
    private static final ConfigurationOptions OPTIONS = ConfigurationOptions.defaults().serializers(
            builder -> builder.register(Parameter.class, ParameterSerializer.INSTANCE)
    );

    @ConfigSerializable
    record ActionEntry(String type, Parameter params) { }

    @Test
    void testAdapter() throws SerializationException {
        BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("TYPE").set("reactions:teleport");
        root.node("loc").set("world,0,64,0");
        root.node("radius").set(5);
        root.node("land").set(true);
        root.node("offsets").setList(Integer.class, List.of(1, 2, 3));
        root.node("emptyMap").raw(Map.of());
        root.node("emptyList").raw(List.of());
        root.node("nullable").set(null);

        Parameter adapted = ParameterSerializer.ADAPTER.adaptMap(root.childrenMap(), "type", "action");
        assertTrue(adapted.isMap());
        assertFalse(adapted.contains("type"));
        assertFalse(adapted.contains("nullable"));
        assertEquals("world,0,64,0", adapted.getText("loc"));
        assertEquals(5, adapted.get("radius").asInt(-1));
        assertTrue(adapted.get("land").asBoolean());
        assertEquals(2, adapted.get("offsets").get(1).asInt(-1));
        assertTrue(adapted.get("emptyMap").isMap());
        assertEquals(0, adapted.get("emptyMap").count());
        assertTrue(adapted.get("emptyList").isList());
        assertEquals(0, adapted.get("emptyList").count());

        assertTrue(ParameterSerializer.ADAPTER.adapt(root.node("missing")).isMissing());
        assertEquals(5, ParameterSerializer.ADAPTER.adapt(root.node("radius")).asInt(-1));
        assertEquals(3, ParameterSerializer.ADAPTER.adapt(Map.of("section", root.node("offsets"))).get("section").count());
    }

    @Test
    void testSerialize() throws SerializationException {
        CommentedConfigurationNode node = CommentedConfigurationNode.root(OPTIONS);
        node.node("keep").set("old").comment("preserved comment");
        node.node("stale").set("remove-me");

        node.set(Parameter.class, Parameter.parseMap("keep:new added:[x <?> y] nested:{flag:true}"));
        assertEquals("new", node.node("keep").getString());
        assertEquals("preserved comment", node.node("keep").comment());
        assertTrue(node.node("stale").virtual());
        assertEquals(List.of("x", "y"), node.node("added").getList(String.class));
        assertTrue(node.node("nested", "flag").getBoolean());

        node.set(Parameter.parseList("x y"));
        assertTrue(node.isList());
        assertEquals(List.of("x", "y"), node.getList(String.class));

        node.set(Parameter.ofValue("plain"));
        assertEquals("plain", node.getString());

        node.set(Parameter.class, Parameter.missing());
        assertTrue(node.isNull());
    }

    static Stream<Parameter> roundTripData() {
        return Stream.of(
                Parameter.ofValue("plain"),
                Parameter.ofValue(),
                Parameter.ofList(),
                Parameter.ofMap(),
                Parameter.parseList("a b c"),
                Parameter.parseMap("host:eu.example.com ports:[25565 25566] empty:{}")
        );
    }

    @ParameterizedTest
    @MethodSource("roundTripData")
    void testRoundTrip(Parameter input) throws SerializationException {
        BasicConfigurationNode root = BasicConfigurationNode.root(OPTIONS);
        root.node("value").set(input);
        Parameter readBack = root.node("value").get(Parameter.class);
        assertNotNull(readBack);
        assertTrue(input.matches(readBack));
    }

    @Test
    void testMissing() throws SerializationException {
        BasicConfigurationNode root = BasicConfigurationNode.root(OPTIONS);

        Parameter missing = root.node("absent").get(Parameter.class);
        assertNotNull(missing);
        assertTrue(missing.isMissing());

        Parameter fallback = Parameter.ofValue("fallback");
        assertSame(fallback, root.node("absent").get(Parameter.class, fallback));

        root.node("present").set("x");
        root.node("present").set(Parameter.class, Parameter.missing());
        assertTrue(root.node("present").virtual());
    }

    @Test
    void testYaml() throws Exception {
        String yamlInput = """
                type: teleport
                params:
                  loc: world,0,64,0
                  radius: 5
                  code: '007'
                """;
        StringWriter out = new StringWriter();
        YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .defaultOptions(OPTIONS)
                .source(() -> new BufferedReader(new StringReader(yamlInput)))
                .sink(() -> new BufferedWriter(out))
                .build();

        CommentedConfigurationNode yamlRoot = loader.load();
        ActionEntry entry = yamlRoot.get(ActionEntry.class);
        assertNotNull(entry);
        assertEquals("teleport", entry.type());
        assertEquals("world,0,64,0", entry.params().getText("loc"));
        assertEquals(5, entry.params().get("radius").asInt(-1));
        assertEquals("007", entry.params().getText("code"));

        yamlRoot.set(ActionEntry.class, entry);
        loader.save(yamlRoot);
        CommentedConfigurationNode reloaded = YamlConfigurationLoader.builder()
                .defaultOptions(OPTIONS)
                .source(() -> new BufferedReader(new StringReader(out.toString())))
                .build()
                .load();
        ActionEntry reloadedEntry = reloaded.get(ActionEntry.class);
        assertNotNull(reloadedEntry);
        assertTrue(entry.params().matches(reloadedEntry.params()));
        assertEquals("007", reloadedEntry.params().getText("code"));
    }
}
