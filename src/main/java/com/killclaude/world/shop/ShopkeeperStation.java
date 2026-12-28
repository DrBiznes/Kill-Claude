package com.killclaude.world.shop;

import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundEntities;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.Playground;
import com.killclaude.world.shop.ShopkeeperEntity.Ware;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** All four shopkeepers side by side, each at a counter with three buttons for what happens in a shop. The rest is as in a run: walk up, look, talk, hit. */
@PlaygroundStation
public final class ShopkeeperStation extends BasicStation {
    private static final int EACH = 7, WIDTH = EACH * 4 + 1, DEPTH = 13, COUNTER = 8;
    private static final String[] BUTTONS = {"buy", "poor", "had"};

    public ShopkeeperStation() {
        super("shopkeepers", "SHOPKEEPERS", District.WORLDS, 60, Blocks.TERRACOTTA);
    }

    static void init() {
        NeoForge.EVENT_BUS.addListener(ShopkeeperStation::onUse);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Stage stage : Stage.values()) {
            int n = stage.number();
            out.add(StationButton.action("layer" + n, "Layer " + n, "meet him", player -> {
                Plot plot = PlaygroundBuilder.plot(this);
                if (plot != null) plot.put(player, middle(stage) + 0.5, 0, COUNTER - 3.5, 0);
            }));
        }
        out.add(StationButton.asPlayer("shop", "In the shop", "starts a run", "killclaude run trial shop terraces"));
        return out;
    }

    private static int middle(Stage stage) {
        return EACH * stage.ordinal() + EACH / 2;
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, 6, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        for (int x = 0; x < WIDTH - 1; x++) {
            for (int z = 2; z < DEPTH; z++) level.setBlockAndUpdate(plot.at(x, -1, z), Blocks.BIRCH_PLANKS.defaultBlockState());
            for (int y = 0; y < 4; y++) level.setBlockAndUpdate(plot.at(x, y, DEPTH - 1), (x % EACH == 0 ? Blocks.STRIPPED_BIRCH_LOG : Blocks.SMOOTH_SANDSTONE).defaultBlockState());
        }
        for (Stage stage : Stage.values()) {
            int m = middle(stage);
            for (int u = -2; u <= 2; u++) level.setBlockAndUpdate(plot.at(m + u, 0, COUNTER), (Math.abs(u) == 2 ? Blocks.CUT_SANDSTONE : Blocks.BIRCH_PLANKS).defaultBlockState());
            for (int i = 0; i < BUTTONS.length; i++) {
                // From where people stand, the first is on the left; the item is on the right.
                BlockPos at = plot.at(m + 2 - i, 1, COUNTER);
                level.setBlockAndUpdate(at, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                BlockPos sign = at.below().north();
                level.setBlockAndUpdate(sign, Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH));
                Component text = Component.translatable("killclaude.sign.staff." + BUTTONS[i] + ".1");
                if (level.getBlockEntity(sign) instanceof SignBlockEntity entity) entity.updateText(t -> t.setMessage(1, text), true);
            }
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:item_display");
            tag.put("item", ware(stage).save(level.registryAccess()));
            tag.putString("billboard", "vertical");
            tag.putString("item_display", "gui");
            Vec3 at = shelf(plot, stage);
            Entity shown = EntityType.loadEntityRecursive(tag, level, e -> {
                e.moveTo(at.x, at.y, at.z);
                return e;
            });
            if (shown != null) PlaygroundEntities.add(level, shown);
        }
    }

    private static ItemStack ware(Stage stage) {
        return stage.ordinal() % 2 == 0 ? new ItemStack(ThrownModule.CHAKRAM.get()) : new ItemStack(Items.BREAD);
    }

    private static Vec3 shelf(Plot plot, Stage stage) {
        return Vec3.atCenterOf(plot.at(middle(stage) - 2, 1, COUNTER));
    }

    /** Nobody of them is saved with the world. */
    @Override
    public void keep(ServerLevel level, Plot plot) {
        for (Stage stage : Stage.values()) {
            Vec3 post = Vec3.atBottomCenterOf(plot.at(middle(stage), 0, COUNTER + 1));
            if (!level.isPositionEntityTicking(BlockPos.containing(post)) || at(level, stage) != null) continue;
            ShopkeeperEntity keeper = Shopkeepers.SHOPKEEPER.get().create(level);
            if (keeper == null) return;
            // The bread is a cook's.
            Site.Trade trade = stage.ordinal() % 2 == 0 ? Site.Trade.SHOP : Site.Trade.FOOD;
            keeper.employ(role(stage), stage, trade, post, Direction.NORTH, 1, () -> List.of(new Ware(shelf(plot, stage), ware(stage))));
            PlaygroundEntities.add(level, keeper);
        }
    }

    private static String role(Stage stage) {
        return "playground/" + stage.number();
    }

    private static ShopkeeperEntity at(ServerLevel level, Stage stage) {
        return level.getEntities(Shopkeepers.SHOPKEEPER.get(), k -> k.isAlive() && k.role().equals(role(stage))).stream().findFirst().orElse(null);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND || !Playground.isPlayground(event.getLevel())) return;
        BlockState clicked = event.getLevel().getBlockState(event.getPos());
        if (!clicked.is(Blocks.STONE_BUTTON)) return;
        Plot plot = PlaygroundBuilder.plot(new ShopkeeperStation());
        if (plot == null) return;
        BlockPos local = event.getPos().subtract(plot.origin());
        for (Stage stage : Stage.values()) {
            int which = middle(stage) + 2 - local.getX();
            if (local.getY() != 1 || local.getZ() != COUNTER || which < 0 || which >= BUTTONS.length) continue;
            ShopkeeperEntity keeper = at(player.serverLevel(), stage);
            if (keeper == null) return;
            switch (which) {
                case 0 -> keeper.bought();
                case 1 -> keeper.tooPoor(7);
                default -> keeper.alreadyHad();
            }
        }
    }
}
