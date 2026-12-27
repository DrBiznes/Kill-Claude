package com.killclaude.rooms.level;

import com.killclaude.director.ShopPlan;
import com.killclaude.world.shop.ShopLines;
import com.killclaude.world.shop.ShopkeeperEntity;
import com.killclaude.world.shop.ShopkeeperEntity.Ware;
import com.killclaude.world.shop.Shopkeepers;
import com.killclaude.world.shop.Stage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Keeps somebody behind every counter of a {@link LiveSite} while the run lasts. Server thread only. */
final class ShopStaff {
    private final LiveSite live;
    private final Map<String, ShopkeeperEntity> here = new HashMap<>();

    ShopStaff(LiveSite live) {
        this.live = live;
    }

    /** They are not saved with the world, so whoever went with their chunk comes back with it. */
    void tick(ShopPlan plan, @Nullable UUID asideFor) {
        for (Site.Clerk clerk : live.site.clerks) {
            ShopkeeperEntity old = here.get(clerk.id());
            if (old != null && !old.isRemoved()) continue;
            Vec3 post = live.site.world(Vec3.atBottomCenterOf(clerk.pos()));
            if (!live.level.isPositionEntityTicking(BlockPos.containing(post))) continue;
            ShopkeeperEntity keeper = Shopkeepers.SHOPKEEPER.get().create(live.level);
            if (keeper == null) return;
            keeper.employ(live.site.id + "/" + clerk.id(), Stage.of(live.run.layer()), clerk.trade(), post, clerk.faces(), clerk.reach(), () -> wares(clerk.trade()));
            if (clerk.trade() == Site.Trade.SHOP) {
                Vec3 aside = live.site.goods.stream().filter(g -> g.id().equals(plan.aside())).findFirst().map(g -> at(g.pos())).orElse(null);
                keeper.brief(switch (plan.theme()) {
                    case ANYTHING -> null;
                    case RANGED -> ShopLines.Event.RANGED;
                    case STURDY -> ShopLines.Event.STURDY;
                }, aside, asideFor, plan.lines().stream().map(line -> (Component) Component.literal(line)).toList());
            }
            keeper.addTag(Site.RUN_TAG);
            live.level.addFreshEntity(keeper);
            here.put(clerk.id(), keeper);
        }
    }

    private List<Ware> wares(Site.Trade trade) {
        List<Ware> out = new ArrayList<>();
        live.loot().offers().forEach((pos, offer) -> {
            if (Site.Trade.of(offer.goods()) == trade) out.add(new Ware(at(pos), offer.stack()));
        });
        return out;
    }

    private Vec3 at(BlockPos pos) {
        return live.site.world(Vec3.atCenterOf(pos));
    }

    /** Whoever sells this, or null if nobody does or he isn't there. */
    @Nullable ShopkeeperEntity of(Site.Goods goods) {
        for (Site.Clerk clerk : live.site.clerks) {
            if (clerk.trade() != Site.Trade.of(goods)) continue;
            ShopkeeperEntity keeper = here.get(clerk.id());
            if (keeper != null && !keeper.isRemoved()) return keeper;
        }
        return null;
    }

    List<ShopkeeperEntity> all() {
        return here.values().stream().filter(k -> !k.isRemoved()).toList();
    }

    void end() {
        here.values().forEach(ShopkeeperEntity::discard);
        here.clear();
    }
}
