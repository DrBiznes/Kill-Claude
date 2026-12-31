package com.killclaude.ranch.play;

import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Sheet;
import net.neoforged.bus.api.IEventBus;

/** Wires the play things. None is built yet: a line here that calls {@link Building#openUp} puts one on sale. */
public final class PlayModule {
    private PlayModule() {}

    public static void init(IEventBus modBus) {
        Boosts.source((player, sheet, run) -> from(Profiles.get(player, Built.PART), sheet));
    }

    /** Each play thing adds its level's percent to its own boost. Public for tests. */
    public static Sheet from(Built built, Sheet sheet) {
        for (Building thing : Building.values()) if (thing.boost() != null) sheet = sheet.plus(thing.boost(), thing.boost().at(built.level(thing)));
        return sheet;
    }
}
