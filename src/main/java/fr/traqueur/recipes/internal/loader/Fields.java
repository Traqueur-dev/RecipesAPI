package fr.traqueur.recipes.internal.loader;

import fr.traqueur.recipes.api.RecipeException.Problem;
import fr.traqueur.recipes.internal.hook.NotReadyException;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The fields of a recipe file, or of a part of it. A wrong value is reported with its field, and a field that nothing
 * read is reported by {@link #end}.
 */
final class Fields {

    private final String prefix;
    private final Map<String, Object> values;
    private final List<Problem> problems;
    /** The items that their plugin has not loaded yet, by field. */
    private final Map<String, NotReadyException> waiting;
    private final Set<String> read = new LinkedHashSet<>();

    private Fields(String prefix, Map<String, Object> values, List<Problem> problems,
                   Map<String, NotReadyException> waiting) {
        this.waiting = waiting;
        this.prefix = prefix;
        this.values = values;
        this.problems = problems;
    }

    static Fields of(ConfigurationSection file, List<Problem> problems) {
        return new Fields("", file.getValues(false), problems, new LinkedHashMap<>());
    }

    void problem(String field, String message) {
        problems.add(new Problem(prefix + field, message));
    }

    void waitFor(String field, NotReadyException reason) {
        waiting.put(prefix + field, reason);
    }

    NotReadyException waiting() {
        return waiting.values().stream().findFirst().orElse(null);
    }

    Set<String> waitingFields() {
        return waiting.keySet();
    }

    /** Reports the fields that were never asked for. */
    void end(String owner) {
        values.keySet().stream().filter(field -> !read.contains(field))
                .forEach(field -> problem(field, owner + " has no such field, it can have: " + String.join(", ", read)));
    }

    /** The value as it is in the file, null when there is none. */
    Object value(String field) {
        read.add(field);
        return values.get(field);
    }

    void text(String field, Consumer<String> action) {
        Object value = value(field);
        if (value instanceof Map || value instanceof List || value instanceof ConfigurationSection) {
            problem(field, "must be a text");
        } else if (value != null) {
            action.accept(value.toString());
        }
    }

    void integer(String field, Consumer<Integer> action) {
        Object value = value(field);
        if (value instanceof Integer number) {
            action.accept(number);
        } else if (value != null) {
            problem(field, "must be a whole number, not \"" + value + "\"");
        }
    }

    void decimal(String field, Consumer<Float> action) {
        Object value = value(field);
        if (value instanceof Number number) {
            action.accept(number.floatValue());
        } else if (value != null) {
            problem(field, "must be a number, not \"" + value + "\"");
        }
    }

    void bool(String field, Consumer<Boolean> action) {
        Object value = value(field);
        if (value instanceof Boolean bool) {
            action.accept(bool);
        } else if (value != null) {
            problem(field, "must be true or false, not \"" + value + "\"");
        }
    }

    <E extends Enum<E>> void choice(String field, Class<E> type, Consumer<E> action) {
        text(field, text -> {
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equalsIgnoreCase(text)) {
                    action.accept(constant);
                    return;
                }
            }
            List<String> names = new ArrayList<>();
            for (E constant : type.getEnumConstants()) {
                names.add(constant.name().toLowerCase(Locale.ROOT));
            }
            problem(field, "\"" + text + "\" is not one of: " + String.join(", ", names));
        });
    }

    /** The part of the file under a field, null when it is not a group of fields. */
    Fields part(String field) {
        return part(field, value(field));
    }

    Fields part(String field, Object value) {
        Map<String, Object> inside = new LinkedHashMap<>();
        if (value instanceof ConfigurationSection section) {
            inside.putAll(section.getValues(false));
        } else if (value instanceof Map<?, ?> map) {
            map.forEach((key, content) -> inside.put(String.valueOf(key), content));
        } else {
            return null;
        }
        return new Fields(prefix + field + ".", inside, problems, waiting);
    }

    Set<String> names() {
        return values.keySet();
    }
}
