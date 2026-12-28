package com.killclaude.playground;

import com.killclaude.KillClaude;
import com.killclaude.playground.stations.WorldStation;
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

    /** Mark a class with this instead of a {@link Station} for boards that are made from a list. */
    public interface Many {
        List<? extends Station> stations();
    }

    private static @Nullable List<Station> all;

    public static synchronized List<Station> all() {
        if (all != null) return all;
        List<Station> found = new ArrayList<>();
        for (ModFileScanData scan : ModList.get().getAllScanData()) {
            scan.getAnnotatedBy(PlaygroundStation.class, ElementType.TYPE).map(data -> data.clazz().getClassName()).distinct().forEach(name -> {
                try {
                    var constructor = Class.forName(name).asSubclass(Object.class).getDeclaredConstructor();
                    constructor.setAccessible(true);
                    Object made = constructor.newInstance();
                    if (made instanceof Many many) found.addAll(many.stations());
                    else found.add((Station) made);
                } catch (ReflectiveOperationException | ClassCastException e) {
                    // One broken station must not take the playground down for everybody else.
                    KillClaude.LOGGER.error("Playground station {} could not be made", name, e);
                }
            });
        }
        found.addAll(WorldStation.missing(found));
        found.sort(Comparator.comparing(Station::district).thenComparingInt(Station::order).thenComparing(Station::id));
        KillClaude.LOGGER.info("Found {} playground stations", found.size());
        all = List.copyOf(found);
        return all;
    }

    public static @Nullable Station get(String id) {
        return all().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }
}
