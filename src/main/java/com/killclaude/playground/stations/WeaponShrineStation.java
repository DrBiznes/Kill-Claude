package com.killclaude.playground.stations;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.loot.LootTuning;
import com.killclaude.combat.loot.WeaponShrine;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.items.Tokens;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Yards;
import com.killclaude.playground.lab.Hands;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** The weapon shrine in the loot market, with a weapon from the first layer to take there, and the layer it thinks it is on. */
@PlaygroundStation
public final class WeaponShrineStation extends BasicStation {
    private static final int TOKENS = 200;

    public WeaponShrineStation() {
        super("weapon_shrine", "WEAPON SHRINE", District.PLOTS, 8, Blocks.CYAN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.action("go", "Go to it", "with 200 Tokens", WeaponShrineStation::go));
        out.add(with("gun", "With a gun", () -> GunBuilds.create("live_wire")));
        out.add(with("blade", "With the Blade", () -> new ItemStack(KitRegistry.BLADE.get())));
        out.add(with("wand", "With a wand", () -> new ItemStack(SpellModule.EMBER_WAND.get())));
        for (int layer = 1; layer <= LootTuning.VERSIONS; layer++) {
            int to = layer;
            out.add(StationButton.action("layer" + layer, "Layer " + layer, "finds are v" + layer, player -> {
                WeaponShrine.newLayer(to, null);
                go(player);
            }));
        }
        return out;
    }

    /** All of them version 1, so that there is something to update. */
    private static StationButton with(String id, String label, Supplier<ItemStack> weapon) {
        return StationButton.action(id, label, "from layer 1", player -> {
            Hands.give(player, weapon.get());
            go(player);
        });
    }

    private static void go(ServerPlayer player) {
        if (Tokens.balance(player) < TOKENS) Tokens.add(player, TOKENS - Tokens.balance(player));
        player.teleportTo(player.serverLevel(), Yards.SHRINE_SPOT.getX() + 0.5, Playground.STAND_Y, Yards.SHRINE_SPOT.getZ() - 2.2, Set.of(), 0, 12);
    }
}
