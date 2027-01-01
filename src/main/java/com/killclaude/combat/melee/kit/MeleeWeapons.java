package com.killclaude.combat.melee.kit;

import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.jetbrains.annotations.Nullable;

/** Every {@link KitWeapon}, the lower tiers first, then by id. */
public final class MeleeWeapons {
    private MeleeWeapons() {}

    private static @Nullable List<MeleeWeapon> all;

    public static synchronized List<MeleeWeapon> all() {
        if (all != null) return all;
        List<MeleeWeapon> found = new ArrayList<>();
        for (ModFileScanData scan : ModList.get().getAllScanData()) {
            scan.getAnnotatedBy(KitWeapon.class, ElementType.TYPE).map(data -> data.clazz().getClassName()).distinct().forEach(name -> {
                try {
                    found.add((MeleeWeapon) Class.forName(name).getDeclaredConstructor().newInstance());
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("can't make the weapon " + name, e);
                }
            });
        }
        found.sort(Comparator.comparing((MeleeWeapon w) -> w.tier()).thenComparing(MeleeWeapon::id));
        if (found.stream().map(MeleeWeapon::id).distinct().count() < found.size()) throw new IllegalStateException("two weapons with one id: " + found);
        all = List.copyOf(found);
        return all;
    }

    /** The kit's weapon of this id, or null. */
    public static @Nullable MeleeWeapon get(String id) {
        for (MeleeWeapon weapon : all()) if (weapon.id().equals(id)) return weapon;
        return null;
    }
}
