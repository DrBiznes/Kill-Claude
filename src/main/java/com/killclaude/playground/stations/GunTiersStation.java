package com.killclaude.playground.stations;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.own.OwnGuns;
import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** The rarity ladder side by side (docs/m1b/gun_rework.md §3): a whole tier of guns at once. {@link GunsStation} and {@link RareGunsStation} have them one by one. */
@PlaygroundStation
public final class GunTiersStation extends BasicStation {
    public GunTiersStation() {
        super("gun_tiers", "GUN TIERS", District.WEAPONS, 12, Blocks.YELLOW_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> buttons = new ArrayList<>();
        for (Tier tier : Tier.values()) {
            List<ItemStack> guns = guns(tier);
            String name = tier.name().toLowerCase(Locale.ROOT);
            buttons.add(StationButton.action(name, "Every " + name + " gun", guns.size() + " guns", player -> Hands.giveAll(player, guns(tier))).with(() -> guns(tier).getFirst()));
        }
        buttons.add(StationButton.action("charge", "Charge the gun you hold", "one step to its payoff", GunTiersStation::charge));
        return buttons;
    }

    private static List<ItemStack> guns(Tier tier) {
        return GunBuilds.all().stream().filter(build -> build.tier() == tier).map(GunBuilds::create).toList();
    }

    private static void charge(ServerPlayer player) {
        OwnGun gun = OwnGuns.of(player.getMainHandItem());
        if (gun != null && gun.charge() > 0) Charge.set(player.getMainHandItem(), gun.charge() - 1);
    }
}
