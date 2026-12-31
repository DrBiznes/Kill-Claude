package com.killclaude.ranch.life;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.StationButton;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.RanchStation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The buttons on the board THE RANCH that show what they do at home, without waiting for it. */
public final class LifeStation {
    private LifeStation() {}

    /** Which of all ideas the button for one after the other shows next. */
    private static int next;

    static List<StationButton> buttons() {
        List<StationButton> all = new ArrayList<>();
        all.add(StationButton.action("life_all", "Life: all at once", "16 pets, 3 minutes", player -> visit(player, meadow -> meadow.everything(20 * 180))));
        for (Ideas.Group group : Ideas.groups()) {
            if (group.ideas().isEmpty()) continue;
            all.add(StationButton.action("life_" + group.id(), "Life: " + group.what(), group.ideas().size() + " at once", player -> visit(player, meadow -> {
                group.ideas().forEach(idea -> hint(player, idea));
                meadow.force(group.ideas());
            })));
        }
        all.add(StationButton.toggle("life_next", "Life: one after the other", () -> StationButton.fit("next: " + StationButton.words(at(next).id()), StationButton.SUB), player -> {
            Idea idea = at(next++);
            show(player, idea);
        }));
        for (Idea idea : Ideas.all()) if (idea.rare()) {
            all.add(StationButton.action("life_" + idea.id(), StationButton.fit("Rare: " + StationButton.words(idea.id()), StationButton.LABEL), "now", player -> show(player, idea)));
        }
        return all;
    }

    private static Idea at(int number) {
        List<Idea> all = List.copyOf(Ideas.all());
        return all.get(Math.floorMod(number, all.size()));
    }

    /** To where one sees it, and it begins as soon as they stand there. */
    public static void show(ServerPlayer player, Idea idea) {
        visit(player, meadow -> {
            look(player, meadow, idea.view());
            hint(player, idea);
            meadow.force(idea.id());
        });
    }

    /** What there is to click, if it takes a person. */
    private static void hint(ServerPlayer player, Idea idea) {
        String says = Games.hint(idea.id());
        if (!says.isEmpty()) player.sendSystemMessage(Component.literal(says));
    }

    /** On a ranch with more pets than there are places, and everything built. */
    private static void visit(ServerPlayer player, Consumer<Meadow> then) {
        Profiles.change(player, Built.PART, built -> {
            for (Building one : Building.values()) if (one.boost() != null) built = built.at(one, Building.TOP);
            return built;
        });
        RanchStation.go(player, 20, true, there -> Meadows.when(there, then));
    }

    /** Stands the player under that view, or flies them there if there is no ground. */
    private static void look(ServerPlayer player, Meadow meadow, Idea.View view) {
        Vec3 eyes = meadow.world(view.eyes()), way = view.at().subtract(view.eyes());
        boolean up = view.eyes().y - HubRanch.MIDDLE.y > 3;
        if (up && player.getAbilities().mayfly) {
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        }
        player.teleportTo(player.serverLevel(), eyes.x, eyes.y - player.getEyeHeight(), eyes.z, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
    }
}
