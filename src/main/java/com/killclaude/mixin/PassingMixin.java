package com.killclaude.mixin;

import com.killclaude.physics.page.Passing;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Whoever a page has thrown passes through the loose things that fly beside them ({@link Passing}). */
@Mixin(value = SubLevelEntityCollision.class, remap = false)
public abstract class PassingMixin {
    @Redirect(method = "collide", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/ActiveSableCompanion;getAllIntersecting(Lnet/minecraft/world/level/Level;Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;)Ljava/lang/Iterable;"))
    private static Iterable<SubLevel> killclaude$onlyThePage(ActiveSableCompanion helper, Level level, BoundingBox3dc box, @Local(argsOnly = true) Entity entity) {
        List<SubLevel> out = new ArrayList<>();
        for (SubLevel body : helper.getAllIntersecting(level, box)) if (Passing.touches(entity, body.getUniqueId())) out.add(body);
        return out;
    }
}
