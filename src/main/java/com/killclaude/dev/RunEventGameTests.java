package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.run.RunEvent;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a run announces ({@link RunEvent}). */
@GameTestHolder(KillClaude.MODID)
public final class RunEventGameTests {
    private RunEventGameTests() {}

    /** Events are read on other threads, so nothing in one may point into the world. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty")
    public static void runEventsHoldOnlyIds(GameTestHelper helper) {
        for (Class<?> event : RunEvent.class.getPermittedSubclasses()) {
            helper.assertTrue(event.isRecord(), event.getSimpleName() + " is not a record");
            for (RecordComponent part : event.getRecordComponents()) {
                helper.assertTrue(plain(part.getGenericType()), event.getSimpleName() + "." + part.getName() + " is a " + part.getGenericType());
            }
        }
        helper.succeed();
    }

    private static boolean plain(Type type) {
        if (type instanceof ParameterizedType many) return Set.of(List.class, Set.class).contains(many.getRawType()) && plain(many.getActualTypeArguments()[0]);
        if (!(type instanceof Class<?> c)) return false;
        if (c.isRecord()) return java.util.Arrays.stream(c.getRecordComponents()).allMatch(part -> plain(part.getGenericType()));
        return c.isPrimitive() || c.isEnum() || c == String.class || c == UUID.class;
    }
}
