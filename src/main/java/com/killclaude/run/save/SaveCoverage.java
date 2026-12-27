package com.killclaude.run.save;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Finds run state that nobody decided about. Every field of a class that holds a run's state is marked {@link Saved} or
 * {@link NotSaved}, so a new field can't be forgotten: the game test that calls this names it.
 */
public final class SaveCoverage {
    private SaveCoverage() {}

    /** @param parts the ids of the parts a save has; a field may only name one of these */
    public static List<String> problems(Class<?> type, Set<String> parts) {
        List<String> out = new ArrayList<>();
        for (Field field : type.getDeclaredFields()) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers()) && Modifier.isFinal(field.getModifiers())) continue;
            String name = type.getSimpleName() + "." + field.getName();
            Saved saved = field.getAnnotation(Saved.class);
            NotSaved not = field.getAnnotation(NotSaved.class);
            if (saved == null && not == null) out.add(name + " is neither @Saved nor @NotSaved: does a run still need it after quitting and coming back?");
            else if (saved != null && not != null) out.add(name + " is both @Saved and @NotSaved");
            else if (saved != null && !parts.contains(saved.value())) out.add(name + " names the part \"" + saved.value() + "\", which no save has");
            else if (not != null && not.value().isBlank()) out.add(name + " is @NotSaved without a reason");
        }
        return out;
    }
}
