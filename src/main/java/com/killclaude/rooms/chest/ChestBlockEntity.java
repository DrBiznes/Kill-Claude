package com.killclaude.rooms.chest;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Only the moving model. It knows nothing: what is in the chest is kept by {@link Chests}, and what it looks like by the client. */
public final class ChestBlockEntity extends BlockEntity implements GeoBlockEntity {
    /** How the chest moves for whoever looks at it. Assigned only from client code. */
    public interface Pose {
        PlayState play(ChestBlockEntity chest, AnimationState<ChestBlockEntity> state);
    }

    public static volatile Pose pose = (chest, state) -> PlayState.STOP;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Client: which refusal it last rattled for. */
    public int rattled;

    public ChestBlockEntity(BlockPos pos, BlockState state) {
        super(ChestModule.ENTITY.get(), pos, state);
    }

    public ChestKind kind() {
        return getBlockState().getBlock() instanceof ChestBlock block ? block.kind : ChestKind.SMALL;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The models carry marks for the times in ChestKind. Without a listener GeckoLib warns about them.
        controllers.add(new AnimationController<>(this, "chest", 0, state -> pose.play(this, state)).setCustomInstructionKeyframeHandler(mark -> {}));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
