package com.killclaude.combat.gun.own;

import io.redspace.irons_artifice.item.GunItem;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/** Iron's Arms' gun with one thing more: if its {@link OwnGun#moves}, its {@code living} animation loops for as long as it is held. */
public final class OwnGunItem extends GunItem {
    public static final String LIVING = "living";
    private static final RawAnimation LOOP = RawAnimation.begin().thenLoop(LIVING);

    private final OwnGun gun;

    OwnGunItem(Properties properties, OwnGun gun) {
        super(properties, gun.profile());
        this.gun = gun;
    }

    public OwnGun gun() {
        return gun;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // First, so that a shot or a reload that moves the same bone wins over it.
        if (gun.moves()) controllers.add(new AnimationController<>(this, LIVING, state -> state.setAndContinue(LOOP)));
        super.registerControllers(controllers);
    }
}
