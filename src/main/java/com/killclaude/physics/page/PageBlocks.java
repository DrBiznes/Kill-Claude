package com.killclaude.physics.page;

import com.killclaude.KillClaude;
import com.killclaude.rooms.block.ClickBlock;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What is clicked in a book. All of them work with a weapon in hand. */
public final class PageBlocks {
    private PageBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);

    /** Red card. Whatever is red turns the page, from either side. Only with the use button, or a stray swing would turn it in a fight. */
    public static final DeferredBlock<Clicked> EDGE = block("page_edge", MapColor.COLOR_RED, false, (player, pos) -> Page.pull(player.serverLevel(), pos));
    /** A parcel two blocks each way, eight of these. A click or a hit shoves it one cell away from you. */
    public static final DeferredBlock<Clicked> PARCEL = block("page_parcel", MapColor.COLOR_BROWN, true, (player, pos) -> PageRoom.shove(player, pos));
    /** Puts a page room back to how it was found. */
    public static final DeferredBlock<Clicked> BACK = block("page_back", MapColor.COLOR_LIGHT_BLUE, false, (player, pos) -> PageRoom.startOver(player, pos));

    private static DeferredBlock<Clicked> block(String name, MapColor colour, boolean takesHits, BiPredicate<ServerPlayer, BlockPos> click) {
        return BLOCKS.registerBlock(name, p -> new Clicked(p, takesHits, click), BlockBehaviour.Properties.of().mapColor(colour).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL));
    }

    static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
    }

    public static final class Clicked extends ClickBlock {
        private final boolean takesHits;
        private final BiPredicate<ServerPlayer, BlockPos> click;

        Clicked(Properties properties, boolean takesHits, BiPredicate<ServerPlayer, BlockPos> click) {
            super(properties, true);
            this.takesHits = takesHits;
            this.click = click;
        }

        @Override
        public boolean takesHits() {
            return takesHits;
        }

        @Override
        public boolean click(ServerPlayer player, BlockPos pos) {
            return click.test(player, pos);
        }
    }
}
