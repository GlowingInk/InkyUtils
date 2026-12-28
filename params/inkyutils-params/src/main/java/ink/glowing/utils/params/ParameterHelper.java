package ink.glowing.utils.params;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

final class ParameterHelper {
    private ParameterHelper() { }

    static final Function<Parameter, String> EMPTY_RAW = _ -> "";

    static final Function<Parameter, String> SERIALIZED_RAW = param -> param.serialize(true);

    static final Function<Parameter, String> VALUE_RAW = Parameter::textValue;

    static int parseIndexKey(@NotNull String key) {
        int length = key.length();
        if (length == 0) return -1;
        for (int i = 0; i < length; i++) {
            char ch = key.charAt(i);
            boolean sign = i == 0 && length > 1 && (ch == '-' || ch == '+');
            if (!sign && Character.digit(ch, 10) < 0) return -1;
        }
        try {
            return Integer.parseInt(key);
        } catch (NumberFormatException _) { // out of the int range
            return -1;
        }
    }

    static @NotNull Parameter getByIndexKey(@NotNull Parameter self, @NotNull String key) {
        int index = parseIndexKey(key);
        return index >= 0 ? self.get(index) : MissingValue.INSTANCE;
    }

    static boolean isAbsent(@Nullable Parameter parameter) {
        return parameter == null || parameter == MissingValue.INSTANCE;
    }

    static @NotNull Parameter orMissing(@Nullable Parameter parameter) {
        return parameter == null ? MissingValue.INSTANCE : parameter;
    }
}
