package com.killclaude.rooms.shrine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Only the moving model. What it shows follows from its block; the hammer, the reels, the dice and the press are told by the server. */
public class ShrineBlockEntity extends BlockEntity implements GeoBlockEntity {
    /** Animations the server starts: {@code triggerAnim(MOVES, STRIKE)}. */
    public static final String MOVES = "shrine", STRIKE = "strike", PULL = "pull";
    /** Ticks of `ring`, after which a used gong is dark. */
    private static final int RINGS = 60;
    private static final RawAnimation IDLE = loop("idle"), OPENED = loop("opened"), USED = loop("used"), OPEN = RawAnimation.begin().thenPlay("open").thenLoop("opened"),
            CLOSE = RawAnimation.begin().thenPlay("close").thenLoop("idle"), RING = RawAnimation.begin().thenPlay("ring").thenLoop("used"), RAISE = RawAnimation.begin().thenPlay("raise").thenLoop("used");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Client: whether it was on when last seen, null before that, and since when that is so, or never if it has not changed before our eyes. */
    private Boolean on;
    private long since = Long.MIN_VALUE;

    public ShrineBlockEntity(BlockPos pos, BlockState state) {
        this(ShrineModule.ENTITY.get(), pos, state);
    }

    protected ShrineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ShrineKind kind() {
        return getBlockState().getBlock() instanceof ShrineBlock block ? block.shrine() : ShrineKind.BOX;
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(name);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, MOVES, 0, this::play).triggerableAnim(STRIKE, RawAnimation.begin().thenPlay(STRIKE)).triggerableAnim(PULL, RawAnimation.begin().thenPlay(PULL)));
    }

    private PlayState play(AnimationState<ShrineBlockEntity> state) {
        look();
        boolean changed = since != Long.MIN_VALUE;
        return state.setAndContinue(switch (kind()) {
            case BOX -> on ? changed ? OPEN : OPENED : changed ? CLOSE : IDLE;
            case COMBAT -> on ? changed ? RING : USED : IDLE;
            case MOUNTAIN -> on ? changed ? RAISE : USED : IDLE;
            case HAMMER, REELS, CHANCE, PRESS -> IDLE;
        });
    }

    private void look() {
        boolean now = getBlockState().getBlock() instanceof ShrineBlock block && block.on(getBlockState());
        if (on != null && on != now && level != null) since = level.getGameTime();
        on = now;
    }

    /** Client: a gong that has rung out, with no light left in it. */
    public boolean dark() {
        if (kind() != ShrineKind.COMBAT || level == null) return false;
        look();
        return on && (since == Long.MIN_VALUE || level.getGameTime() - since > RINGS);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
