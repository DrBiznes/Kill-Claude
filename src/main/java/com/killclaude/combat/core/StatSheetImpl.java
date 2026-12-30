package com.killclaude.combat.core;

import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;

/** value = (base + sum of ADD) * product of MULTIPLY. Values are cached per stat and recomputed lazily. */
final class StatSheetImpl implements StatSheet {
    private static final Stat[] STATS = Stat.values();

    private static final class Mod {
        final ResourceLocation source;
        final Stat stat;
        Op op;
        double value;

        Mod(ResourceLocation source, Stat stat, Op op, double value) {
            this.source = source;
            this.stat = stat;
            this.op = op;
            this.value = value;
        }
    }

    private final double[] base = new double[STATS.length];
    private final double[] cache = new double[STATS.length];
    /** Bit per stat ordinal: cached value is stale. */
    private int dirty = -1;
    private final ArrayList<Mod> mods = new ArrayList<>(4);
    private final boolean readOnly;

    StatSheetImpl(boolean player, boolean readOnly) {
        for (Stat stat : STATS) base[stat.ordinal()] = stat.base;
        if (!player) base[Stat.CRIT_CHANCE.ordinal()] = 0.0;
        this.readOnly = readOnly;
    }

    @Override
    public StatSheet copy() {
        StatSheetImpl copy = new StatSheetImpl(true, false);
        System.arraycopy(base, 0, copy.base, 0, base.length);
        for (Mod mod : mods) copy.mods.add(new Mod(mod.source, mod.stat, mod.op, mod.value));
        return copy;
    }

    @Override
    public double get(Stat stat) {
        int i = stat.ordinal();
        int bit = 1 << i;
        if ((dirty & bit) != 0) {
            double add = base[i];
            double mul = 1.0;
            for (int m = 0, n = mods.size(); m < n; m++) {
                Mod mod = mods.get(m);
                if (mod.stat != stat) continue;
                if (mod.op == Op.ADD) add += mod.value;
                else mul *= mod.value;
            }
            cache[i] = add * mul;
            dirty &= ~bit;
        }
        return cache[i];
    }

    @Override
    public void setBase(Stat stat, double value) {
        if (readOnly) return;
        base[stat.ordinal()] = value;
        dirty |= 1 << stat.ordinal();
    }

    @Override
    public void setModifier(ResourceLocation source, Stat stat, Op op, double value) {
        if (readOnly) return;
        dirty |= 1 << stat.ordinal();
        for (int m = 0, n = mods.size(); m < n; m++) {
            Mod mod = mods.get(m);
            if (mod.stat == stat && mod.source.equals(source)) {
                mod.op = op;
                mod.value = value;
                return;
            }
        }
        mods.add(new Mod(source, stat, op, value));
    }

    @Override
    public void removeModifiers(ResourceLocation source) {
        if (readOnly) return;
        for (int m = mods.size() - 1; m >= 0; m--) {
            Mod mod = mods.get(m);
            if (mod.source.equals(source)) {
                dirty |= 1 << mod.stat.ordinal();
                mods.remove(m);
            }
        }
    }
}
