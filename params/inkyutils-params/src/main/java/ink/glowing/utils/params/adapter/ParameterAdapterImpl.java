package ink.glowing.utils.params.adapter;

import ink.glowing.utils.bool.BooleanUtils;
import ink.glowing.utils.bool.TriState;
import ink.glowing.utils.params.Parameter;
import ink.glowing.utils.params.ParameterEditor;
import ink.glowing.utils.params.Parameterizable;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

// TODO Maybe use ink.glowing.utils.params.maxDepth
final class ParameterAdapterImpl implements ParameterAdapter {
    static final ParameterAdapter STANDARD = new ParameterAdapterImpl(UnaryOperator.identity());

    private final @NotNull UnaryOperator<@Nullable Object> unwrapper;

    ParameterAdapterImpl(@NotNull UnaryOperator<@Nullable Object> unwrapper) {
        this.unwrapper = unwrapper;
    }

    @Override
    public @NotNull Parameter adapt(@Nullable Object rawValue) {
        Object value = unwrapper.apply(rawValue);
        return switch (value) {
            case null -> Parameter.missing();
            case Parameter param -> param;
            case Parameterizable param -> param.asParameter();
            case CharSequence text -> Parameter.ofValue(text.toString());
            case Boolean bool -> Parameter.ofValue(bool);
            case TriState state -> Parameter.ofValue(state);
            case Number num -> Parameter.ofValue(num);
            case Enum<?> constant -> Parameter.ofValue(constant);
            case Map<?, ?> map -> adaptMap(map, BooleanUtils.always(false));
            case Iterable<?> iterable -> adaptList(iterable);
            case Object[] array -> adaptObjectArray(array);
            case int[] ints -> adaptArray(ints.length, i -> Parameter.ofValue(ints[i]));
            case long[] longs -> adaptArray(longs.length, i -> Parameter.ofValue(longs[i]));
            case double[] doubles -> adaptArray(doubles.length, i -> Parameter.ofValue(doubles[i]));
            case float[] floats -> adaptArray(floats.length, i -> Parameter.ofValue(floats[i]));
            case boolean[] bools -> adaptArray(bools.length, i -> Parameter.ofValue(bools[i]));
            case short[] shorts -> adaptArray(shorts.length, i -> Parameter.ofValue(shorts[i]));
            case byte[] bytes -> adaptArray(bytes.length, i -> Parameter.ofValue(bytes[i]));
            case char[] chars -> adaptArray(chars.length, i -> Parameter.ofValue(Character.toString(chars[i])));
            default -> Parameter.ofValue(value.toString());
        };
    }

    @Override
    public @NotNull Parameter adaptMap(@NotNull Map<?, ?> map, @NotNull Predicate<@NotNull String> ignoredKeys) {
        if (map.isEmpty()) return Parameter.ofMap();
        ParameterEditor.OfMap editor = null;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            Object rawKey = entry.getKey();
            if (rawKey == null) continue;
            String key = rawKey.toString();
            if (ignoredKeys.test(key)) continue;
            Parameter adapted = adapt(entry.getValue());
            if (!adapted.isMissing()) {
                if (editor == null) editor = Parameter.ofMap().editMap();
                editor.put(key, adapted);
            }
        }
        return editor == null ? Parameter.ofMap() : editor.finish();
    }

    @Override
    public @NotNull Parameter adaptList(@NotNull Iterable<?> values) {
        if (values instanceof Collection<?> col && col.isEmpty()) {
            return Parameter.ofList();
        }
        if (values instanceof List<?> srcList) {
            List<Parameter> out = null;
            for (int i = 0, size = srcList.size(); i < size; i++) {
                Parameter adapted = adapt(srcList.get(i));
                if (!adapted.isMissing()) {
                    if (out == null) out = new ArrayList<>(size - i);
                    out.add(adapted);
                }
            }
            return out == null ? Parameter.ofList() : Parameter.ofList(out);
        }
        List<Parameter> list = null;
        int expected = values instanceof Collection<?> col ? col.size() : 4;
        for (Object element : values) {
            Parameter adapted = adapt(element);
            if (!adapted.isMissing()) {
                if (list == null) list = new ArrayList<>(expected);
                list.add(adapted);
            }
        }
        return list == null ? Parameter.ofList() : Parameter.ofList(list);
    }

    private @NotNull Parameter adaptObjectArray(@NotNull Object[] array) {
        if (array.length == 0) return Parameter.ofList();
        List<Parameter> list = null;
        for (int i = 0; i < array.length; i++) {
            Parameter adapted = adapt(array[i]);
            if (!adapted.isMissing()) {
                if (list == null) list = new ArrayList<>(array.length - i);
                list.add(adapted);
            }
        }
        return list == null ? Parameter.ofList() : Parameter.ofList(list);
    }

    private static @NotNull Parameter adaptArray(int length, @NotNull IntFunction<Parameter> mapper) {
        if (length == 0) return Parameter.ofList();
        List<Parameter> list = new ArrayList<>(length);
        for (int i = 0; i < length; i++) list.add(mapper.apply(i));
        return Parameter.ofList(list);
    }
}
