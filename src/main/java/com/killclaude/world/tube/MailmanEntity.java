package com.killclaude.world.tube;

import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.hub.people.ResidentEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Claude with the mailbag, one of the hub's people like any other, but at another station every minute. {@link Mailman} sends him round. */
public final class MailmanEntity extends ResidentEntity {
    /** His lines are where everybody's are, {@code killclaude.people.mailman}, in tubes.json. */
    public static final String ID = "mailman";

    /** On his way into the cabin, or in a tube. */
    private boolean leaving;

    public MailmanEntity(EntityType<? extends MailmanEntity> type, Level level) {
        super(type, level);
    }

    /** He has arrived: beside the door, looking at whoever comes. */
    void arrive(TubeNet.Stop stop, boolean after) {
        leaving = false;
        settle(new Resident(ID, "", stop.faces().toYRot(), 0, false, true, false, true, () -> new ItemStack(Items.PAPER)), after, TubeStation.beside(stop));
    }

    void quay(Vec3 at) {
        leaving = false;
        settle(new Resident(ID, "", -45, 0, false, true, false, true, () -> new ItemStack(Items.PAPER)), false, at);
    }

    void leave(Vec3 cabin) {
        leaving = true;
        getNavigation().moveTo(cabin.x, cabin.y, cabin.z, 1);
    }

    @Override
    protected boolean keepsPost() {
        return !leaving;
    }
}
