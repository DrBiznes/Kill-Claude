package com.killclaude.playground;

import com.killclaude.KillClaude;
import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.jetbrains.annotations.Nullable;

/** Every class marked {@link PlaygroundStation}, found in the mod's scan data. */
public final class Stations {
    private Stations() {}

    private static @Nullable List<Station> all;

    public static synchronized List<Station> all() {
        if (all != null) return all;
        List<Station> found = new ArrayList<>();
        for (ModFileScanData scan : ModList.get().getAllScanData()) {
            scan.getAnnotatedBy(PlaygroundStation.class, ElementType.TYPE).map(data -> data.clazz().getClassName()).distinct().forEach(name -> {
                try {
                    var constructor = Class.forName(name).asSubclass(Station.class).getDeclaredConstructor();
                    constructor.setAccessible(true);
                    found.add(constructor.newInstance());
                } catch (ReflectiveOperationException | ClassCastException e) {
                    // One broken station must not take the playground down for everybody else.
                    KillClaude.LOGGER.error("Playground station {} could not be made", name, e);
                }
            });
        }
        found.sort(Comparator.comparing(Station::district).thenComparingInt(Station::order).thenComparing(Station::id));
        KillClaude.LOGGER.info("Found {} playground stations", found.size());
        all = List.copyOf(found);
        return all;
    }

    public static @Nullable Station get(String id) {
        return all().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }
}
