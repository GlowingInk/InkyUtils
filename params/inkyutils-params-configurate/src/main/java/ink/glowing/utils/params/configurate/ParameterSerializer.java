package ink.glowing.utils.params.configurate;

import ink.glowing.utils.params.Parameter;
import ink.glowing.utils.params.adapter.ParameterAdapter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.serialize.TypeSerializer;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;

import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Configurate {@link TypeSerializer} for {@link Parameter}.
 * <p>
 * Register with {@link TypeSerializerCollection.Builder#register(Class, TypeSerializer) register(Parameter.class, ParameterSerializer.INSTANCE)}.
 */
public final class ParameterSerializer implements TypeSerializer<Parameter> {
    /**
     * A {@link ParameterAdapter} that unwraps {@link ConfigurationNode}s into {@link Parameter}s.
     */
    public static final ParameterAdapter ADAPTER = ParameterAdapter.ofUnwrapping(ParameterSerializer::unwrapNode);

    /**
     * The shared {@link Parameter} serializer.
     */
    public static final ParameterSerializer INSTANCE = new ParameterSerializer();

    private ParameterSerializer() { }

    private static @Nullable Object unwrapNode(@Nullable Object value) {
        if (!(value instanceof ConfigurationNode node)) return value;
        if (node.virtual() || node.isNull()) return null;
        if (node.isMap()) return node.childrenMap();
        if (node.isList()) return node.childrenList();
        return node.rawScalar();
    }

    @Override
    public @NotNull Parameter deserialize(@NotNull Type type, @NotNull ConfigurationNode node) {
        return ADAPTER.adapt(node);
    }

    @Override
    public void serialize(@NotNull Type type, @Nullable Parameter obj, @NotNull ConfigurationNode node) {
        writeNode(obj == null ? Parameter.missing() : obj, node);
    }

    @Override
    public @NotNull Parameter emptyValue(@NotNull Type specificType, @NotNull ConfigurationOptions options) {
        return Parameter.missing();
    }

    private static void writeNode(@NotNull Parameter parameter, @NotNull ConfigurationNode target) {
        if (parameter.isMissing()) {
            target.raw(null);
        } else if (parameter.isMap()) {
            writeMap(parameter, target);
        } else if (parameter.isList()) {
            writeList(parameter, target);
        } else {
            target.raw(parameter.textValue());
        }
    }

    private static void writeMap(@NotNull Parameter parameter, @NotNull ConfigurationNode target) {
        if (parameter.count() == 0) {
            target.raw(Collections.emptyMap());
            return;
        }
        Set<Object> unvisitedKeys = target.isMap()
                ? new HashSet<>(target.childrenMap().keySet())
                : null;
        if (unvisitedKeys == null) {
            target.raw(Collections.emptyMap());
        }
        for (String key : parameter.keys()) {
            writeNode(parameter.get(key), target.node(key));
            if (unvisitedKeys != null) unvisitedKeys.remove(key);
        }
        if (unvisitedKeys != null) {
            for (Object unused : unvisitedKeys) {
                target.removeChild(unused);
            }
        }
    }

    private static void writeList(@NotNull Parameter parameter, @NotNull ConfigurationNode target) {
        target.raw(Collections.emptyList());
        for (int i = 0, count = parameter.count(); i < count; i++) {
            Parameter element = parameter.get(i);
            if (!element.isMissing()) {
                writeNode(element, target.appendListNode());
            }
        }
    }
}
