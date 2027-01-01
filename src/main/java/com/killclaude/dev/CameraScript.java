package com.killclaude.dev;

import com.killclaude.combat.spell.wand.Wands;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.Blocks;
import static com.killclaude.dev.PlaygroundSelfTest.aimNow;
import static com.killclaude.dev.PlaygroundSelfTest.cameraNow;
import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.closeUp;
import static com.killclaude.dev.PlaygroundSelfTest.look;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.viewNow;
import static com.killclaude.dev.PlaygroundSelfTest.walk;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.camera.Ceremony;
import com.killclaude.camera.Films;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.physics.SableBridge;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.playground.Yards;
import com.killclaude.layout.FinalBoss;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import com.killclaude.world.miniature.ShownWorld;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Our camera (docs/CAMERA.md), with the real keys. For {@link PlaygroundSelfTest}. */
final class CameraScript {
    private CameraScript() {}

    static void camera(Map<String, PlacedButton> buttons) {
        stand(0.5, -20.5, 0);
        // The world has just been built, and the ticks it cost are still being caught up on.
        then(60, player -> closeUp = true);
        if ("crossing".equals(System.getenv("KC_CAMERA"))) {
            crossings(buttons, System.getenv("KC_SELFTEST_BEHIND") == null ? "first_person" : "shoulder");
            return;
        }
        sees("first_person", "to begin with");
        key("v");
        sees("shoulder", "V turns it on");
        double[] was = new double[1];
        then(10, player -> was[0] = cameraNow);
        press(buttons, "camera/farther", 10);
        press(buttons, "camera/farther", 30);
        then(2, player -> check("the camera stands farther off", cameraNow > was[0] + 0.5, was[0] + " then " + cameraNow));
        press(buttons, "camera/nearer", 10);
        press(buttons, "camera/nearer", 30);
        then(2, player -> check("and nearer again", Math.abs(cameraNow - was[0]) < 0.2, was[0] + " then " + cameraNow));
        // Sideways, on and stopping, a jump.
        for (String keys : new String[] {"d", "a", "w", "wj", ""}) then(14, player -> walk = keys);
        key("5");
        sees("first_person", "F5 leaves it");
        key("5");
        sees("third_person_back", "then F5 is Minecraft's");
        key("v");
        sees("shoulder", "V over F5's view");
        key("v");
        sees("third_person_back", "and back to it");
        key("5");
        sees("third_person_front", "F5 again");
        key("5");
        sees("first_person", "and once round");
        // With their back to a board, the camera has to come in.
        var wall = buttons.get("camera/shoulder").buttonPos();
        stand(wall.getX() + 0.5, wall.getZ() + 0.7, 0);
        press(buttons, "camera/shoulder", 20);
        sees("shoulder", "at a wall");
        press(buttons, "camera/shoulder", 20);
        sees("first_person", "by the button, off");
        stand(0.5, -20.5, 0);
        for (String keys : new String[] {"d", "a", "w", "wj", ""}) then(14, player -> walk = keys);
        for (String shake : new String[] {"shake_small", "shake_big"}) press(buttons, "camera/" + shake, 24);
        film(Kind.ENTRANCE, 46);
        film(Kind.GATE, 68);
        film(Kind.ARRIVAL, 34);
        // The same from behind, the view the game starts in: each film ends there too.
        key("v");
        for (Kind kind : new Kind[] {Kind.ENTRANCE, Kind.GATE, Kind.ARRIVAL}) {
            then(8, player -> Films.play(player, kind));
            sees("film", kind + " runs, from behind");
            then(kind == Kind.GATE ? 68 : kind == Kind.ENTRANCE ? 46 : 34, player -> {});
            sees("shoulder", kind + " ends behind them");
        }
        crossing(buttons, "", "", "shoulder", "from behind");
        key("v");
        sees("first_person", "and V goes back to their eyes");
        crossing(buttons, "", "", "first_person", "through their eyes");
        then(12, player -> Films.play(player, Kind.ENTRANCE));
        key("J");
        sees("film", "jump doesn't skip the entrance");
        then(46, player -> {});
        sees("first_person", "and it ends by itself");
        press(buttons, "camera/boss", 20);
        boolean[] seen = new boolean[2];
        for (int i = 0; i < 190; i++) then(4, player -> {
            Run run = RunManager.current();
            if (run == null || player.level().dimension() != KcIds.RUN) return;
            seen[0] |= fighting(player) && viewNow.equals("film");
            if (seen[1]) return;
            // Into the middle of its room, as somebody who has walked in.
            seen[1] = true;
            LiveSite site = run.sites().stream().filter(s -> s.site.id.equals("line_of_sight")).findFirst().orElseThrow();
            run.teleport(player, site.site.world(new Vec3(0.5, 9, 201.5)), 0);
        });
        then(5, player -> check("the boss is shown", seen[0], viewNow));
        sees("first_person", "and the fight has their eyes");
        then(10, player -> {
            closeUp = false;
            RunManager.leave();
        });
    }

    /**
     * Only the way to the next layer ({@code KC_CAMERA=crossing}): standing, wearing every common and then every uncommon item, walking while
     * they are put together, under a low roof, and with no model.
     */
    private static void crossings(Map<String, PlacedButton> buttons, String view) {
        crossing(buttons, "", "terraces", view, "standing");
        // What they wear and hold comes apart and is put together with them.
        for (String[] set : new String[][] {{"common", "token_stream"}, {"uncommon", "long_poll"}}) {
            press(buttons, "player/clear_inv", 5);
            press(buttons, "items/" + set[0], 10);
            // What had no room lies at their feet.
            then(1, player -> player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(40)).forEach(Entity::discard));
            then(10, player -> player.getInventory().setItem(player.getInventory().selected, GunBuilds.create(set[1])));
            crossing(buttons, set[0].equals("common") ? "" : "wd", "sandbox", view, "with every " + set[0] + " item");
        }
        press(buttons, "player/clear_inv", 5);
        stand(0.5, -20.5, 0);
        // Two swords, one of them drawn by a layer of ours.
        then(10, player -> player.getInventory().setItem(player.getInventory().selected, new ItemStack(MeleeModule.TAB_AND_SHIFT.get())));
        then(20, player -> roof(player, Blocks.SMOOTH_STONE));
        crossing(buttons, "", "frontier", view, "under a low roof");
        then(10, player -> roof(player, Blocks.AIR));
        crossing(buttons, "", null, view, "with no model");
        then(20, player -> closeUp = false);
    }

    private static void roof(ServerPlayer player, net.minecraft.world.level.block.Block block) {
        BlockPos over = BlockPos.containing(0.5, Playground.STAND_Y + 3, -20.5);
        for (BlockPos at : BlockPos.betweenClosed(over.offset(-7, 0, -7), over.offset(7, 0, 7))) player.serverLevel().setBlock(at, block.defaultBlockState(), 18);
    }

    /**
     * Apart, through the black and together again (docs/CAMERA.md §4d), ten pictures a second.
     *
     * @param keys  are held while they are put together
     * @param world that is shown, any if empty, or null for no Keeper and no model
     */
    private static void crossing(Map<String, PlacedButton> buttons, String keys, @org.jetbrains.annotations.Nullable String world, String view, String what) {
        int gone = Films.leaveTicks(1);
        then(20, player -> PlaygroundSelfTest.filming = true);
        if (world == null) {
            // As between two stages of the ending: at once, and nobody shows anything.
            Ceremony[] alone = new Ceremony[1];
            then(1, player -> alone[0] = new Ceremony(player.serverLevel(), null, null));
            for (int i = 0; i <= gone; i++) then(1, player -> alone[0].tick(List.of(player), List.of()));
            sees("film", "the crossing steps out, " + what);
            then(1, player -> Films.land(List.of(player), List.of()));
        } else {
            if (world.isEmpty()) press(buttons, "camera/crossing", 1);
            else then(1, player -> Films.cross(player, world));
            // The Keeper turns round and unpacks it.
            then(Ceremony.TURN_TICKS + ShownWorld.UNPACK_TICKS + Films.START_TICKS, player -> {});
            then(1, player -> KillClaude.LOGGER.info("[selftest] crossing {}: begins to come apart", what));
            sees("film", "the crossing steps out, " + what);
            then(gone - Films.START_TICKS, player -> {});
        }
        then(4, player -> {});
        then(16, player -> walk = keys);
        then(30, player -> KillClaude.LOGGER.info("[selftest] crossing {}: half put together", what));
        then(40, player -> {
            walk = "";
            PlaygroundSelfTest.filming = false;
        });
        sees(view, "the crossing comes back, " + what);
    }

    /** Every boss's film from the board BOSS INTROS, or with {@code KC_INTRO} only that boss's. The last one is skipped, and its boss must not wait. */
    static void intros(Map<String, PlacedButton> buttons) {
        String only = System.getenv("KC_INTRO");
        List<String> keys = buttons.keySet().stream().filter(key -> key.startsWith("intros/") && (only == null || key.equals("intros/" + only))).sorted().toList();
        stand(0.5, -20.5, 0);
        then(60, player -> closeUp = true);
        for (String key : keys) {
            press(buttons, key, 16);
            then(1, player -> KillClaude.LOGGER.info("[selftest] film {} at {}", key, System.currentTimeMillis()));
            sees("film", key);
            then(4, player -> check(key + ": nothing hurts whoever watches", Films.shielded(player), "shielded"));
            // Its song goes with its film (docs/SOUND.md §3c): held back at first, and there at full strength once the name is up.
            net.minecraft.resources.ResourceLocation boss = com.killclaude.KcIds.id(key.substring("intros/".length()));
            com.killclaude.sound.Tracks.Moment song = com.killclaude.sound.Tracks.of(boss, net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(boss).getDescription().getString());
            then(2, player -> check(key + ": the film holds its song back", !com.killclaude.sound.SoundModule.entrance.get().equals("NONE"), com.killclaude.sound.SoundModule.entrance.get()));
            then(148, player -> {});
            sees("first_person", key + " is over");
            then(2, player -> {
                String hears = com.killclaude.sound.SoundModule.sounding.get();
                KillClaude.LOGGER.info("[selftest] {} is up and plays \"{}\"", key, hears);
                check(key + ": the song is free again", com.killclaude.sound.SoundModule.entrance.get().equals("NONE"), com.killclaude.sound.SoundModule.entrance.get());
                if (song != null) check(key + ": its song plays", hears.equals(song.first().id()) || hears.equals(song.first().orElse()), "hears \"" + hears + "\"");
            });
        }
        if (keys.isEmpty()) return;
        press(buttons, keys.getLast(), 16);
        key("J");
        sees("first_person", "jump skips a boss");
        then(30, player -> check("a boss nobody watches gets up at once",
                player.serverLevel().getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(60)).stream().noneMatch(BossEntity::waits), "waits"));
        then(60, player -> closeUp = false);
    }

    /**
     * Every boss comes in where it really does: a run that starts at it, and the player walks into its room, or rings the bell
     * for a layer's last one. With {@code KC_INTRO} only that branch's, or that last boss's.
     */
    static void introArenas(Map<String, PlacedButton> buttons) {
        String only = System.getenv("KC_INTRO");
        List<String> runs = new ArrayList<>();
        for (Wings.Wing wing : Wings.all()) if (wing.boss() != null) runs.add("boss " + wing.id());
        for (Layer layer : Layers.ALL) for (FinalBoss boss : layer.finals()) runs.add("final " + boss.id());
        stand(0.5, -20.5, 0);
        then(60, player -> closeUp = true);
        for (String command : runs) {
            String id = command.substring(command.indexOf(' ') + 1);
            if (only != null && !only.equals(id)) continue;
            boolean last = command.startsWith("final");
            then(20, player -> player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "killclaude run " + command));
            int[] at = new int[3];
            for (int i = 0; i < 150; i++) then(4, player -> {
                Run run = RunManager.current();
                if (at[0] == 2 || run == null || player.level().dimension() != KcIds.RUN) return;
                at[1]++;
                if (at[0] == 0 && at[1] >= 45) {
                    if (last) {
                        run.ringBell(player);
                        if (at[1] < 52) return;
                        run.ringBell(player);
                    } else walkIn(run, player, id);
                    at[0] = 1;
                }
                if (at[0] != 1) return;
                // A room that only begins once something else has happened: begin it.
                if (at[2] == 0 && at[1] == 75 && !last) run.sites().stream().filter(s -> !s.site.bosses.isEmpty()).forEach(s -> s.site.bosses.keySet().forEach(s::start));
                if (at[2] == 0 && viewNow.equals("film")) {
                    at[2] = at[1];
                    KillClaude.LOGGER.info("[selftest] film arena/{} at {}", id, System.currentTimeMillis());
                }
                if (at[2] > 0 && at[1] > at[2] + 40 || at[1] > 130) {
                    check(id + ": its boss is shown in its room", at[2] > 0, viewNow);
                    at[0] = 2;
                    RunManager.leave();
                }
            });
        }
        then(40, player -> closeUp = false);
    }

    /** Into the room of the branch's boss from the side the player is on, onto its floor. */
    private static void walkIn(Run run, ServerPlayer player, String wing) {
        LiveSite live = run.sites().stream().filter(s -> !s.site.bosses.isEmpty()).min(Comparator.comparingInt(s -> s.site.id.equals(wing) ? 0 : 1)).orElse(null);
        if (live == null) return;
        for (Site.Fight fight : live.site.fights) {
            Site.Boss boss = live.site.bosses.get(fight.id());
            if (boss == null) continue;
            AABB room = live.site.world(fight.trigger());
            Vec3 from = player.position(), to = live.site.world(boss.at());
            double x = Mth.clamp(from.x, Math.min(room.minX + 2, room.getCenter().x), Math.max(room.maxX - 2, room.getCenter().x));
            double z = Mth.clamp(from.z, Math.min(room.minZ + 2, room.getCenter().z), Math.max(room.maxZ - 2, room.getCenter().z));
            double y = room.minY + 0.2;
            for (double high = Math.min(room.maxY - 2, to.y + 6); high > room.minY - 3; high--) {
                BlockPos feet = BlockPos.containing(x, high, z);
                if (!player.level().getBlockState(feet).isAir() || player.level().getBlockState(feet.below()).isAir()) continue;
                y = feet.getY();
                break;
            }
            run.teleport(player, new Vec3(x, y, z), (float) Math.toDegrees(Math.atan2(-(to.x - x), to.z - z)));
            return;
        }
    }

    /** Playing with the view over the shoulder on: a gun and a wand that hit what the crosshair is on, a scope, the chairlift, a Guardian. */
    static void use(Map<String, PlacedButton> buttons) {
        PlaygroundSelfTest.view(60, Yards.LINE_X - 1.0, Playground.STAND_Y, Yards.LANE_Z, -90, 0, false);
        press(buttons, "player/clear_inv", 5);
        press(buttons, "targets/row", 40);
        then(5, player -> closeUp = true);
        key("v");
        for (String weapon : new String[] {"token_stream", "long_poll", "wand"}) {
            press(buttons, "targets/row", 30);
            then(30, player -> {
                player.getInventory().setItem(0, weapon.equals("wand") ? new ItemStack(Wands.SPARK_WAND.get()) : GunBuilds.create(weapon));
                player.getInventory().selected = 0;
                player.connection.send(new ClientboundSetCarriedItemPacket(0));
            });
            then(40, ArtificeBridge::reloadForTest);
            for (int i = 0; i < 5; i++) {
                then(6, player -> look(player, targets(player).getFirst().getBoundingBox().getCenter()));
                then(4, player -> walk = "1f");
                then(8, player -> walk = "");
            }
            then(15, player -> check(weapon + " hits", targets(player).stream().anyMatch(LivingEntity::hasCustomName), viewNow));
            sees("shoulder", "with " + weapon);
            if (!weapon.equals("long_poll")) continue;
            then(20, player -> walk = "u");
            sees("first_person", "through the scope");
            then(12, player -> walk = "");
            sees("shoulder", "and out of it");
        }
        press(buttons, "targets/remove", 5);

        Board board = PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals("chairlift")).findFirst().orElseThrow();
        BlockPos front = buttons.get("chairlift/ride").buttonPos().relative(board.facing(), 6);
        // Something to click in the world: what the middle of the picture is on is what a click takes.
        BlockPos button = front.relative(board.facing().getOpposite(), 3), wall = button.relative(board.facing().getOpposite());
        Vec3 face = Vec3.atCenterOf(button).relative(board.facing().getOpposite(), 0.42);
        PlaygroundSelfTest.view(20, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), 0, false);
        then(10, player -> {
            player.serverLevel().setBlock(wall, Blocks.STONE.defaultBlockState(), 18);
            player.serverLevel().setBlock(button, Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE, AttachFace.WALL).setValue(ButtonBlock.FACING, board.facing()), 18);
        });
        String[] from = {"the crosshair is on a button", "and from a step beside it", "and on one that stands free"};
        for (int i = 0; i < from.length; i++) {
            String what = from[i];
            if (i == 1) {
                then(6, player -> walk = "d");
                then(10, player -> walk = "");
            }
            // Nothing behind it for two blocks: only the button itself can be what is aimed at.
            if (i == 2) then(5, player -> player.serverLevel().setBlock(wall, Blocks.AIR.defaultBlockState(), 18));
            then(10, player -> look(player, face));
            then(8, player -> check(what, button.equals(PlaygroundSelfTest.crosshair) && viewNow.equals("shoulder"), PlaygroundSelfTest.crosshair + " for " + button + " in " + viewNow));
        }
        then(5, player -> player.serverLevel().setBlock(button, Blocks.AIR.defaultBlockState(), 18));
        PlaygroundSelfTest.view(80, front.getX() + 0.5, Playground.STAND_Y, front.getZ() + 0.5, board.facing().getOpposite().toYRot(), 0, false);
        press(buttons, "chairlift/ride", 5);
        int[] seats = new int[2];
        for (int i = 0; i < 40; i++) then(9, player -> {
            if (!player.isPassenger()) return;
            seats[0]++;
            if (viewNow.equals("shoulder")) seats[1]++;
        });
        then(5, player -> check("on the chairlift", seats[0] > 3 && seats[1] == seats[0], seats[1] + " of " + seats[0] + " looks on it, at " + player.position()));
        sees("shoulder", "off the chairlift");

        EndingScript.visit("drive");
        press(buttons, "drive/thermostat", 20);
        then(20, player -> walk = "w");
        then(2, player -> check("a Guardian has its own camera", GuardianRideEntity.isDriving(player) && viewNow.equals("third_person_back"), viewNow));
        then(20, player -> walk = "c");
        then(10, player -> walk = "");
        sees("shoulder", "and out of it");
        // The Hookshot takes the anchor nearest the crosshair, to either side of it, and the hook flies from the eyes straight at it.
        press(buttons, "player/clear_inv", 5);
        press(buttons, "hookshot/take", 5);
        PlaygroundSelfTest.view(20, Yards.HOOK_START.getX() + 0.5, Yards.HOOK_START.getY(), Yards.HOOK_START.getZ() + 0.5, 0, 0, false);
        BlockPos anchor = Yards.HOOK_ANCHORS.getFirst();
        for (double beside : new double[] {0.9, -0.9}) {
            then(12, player -> look(player, Vec3.atCenterOf(anchor).add(beside, 0, 0)));
            then(12, player -> {
                Vec3 eye = player.getEyePosition();
                var line = player.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(player.getLookAngle().scale(40)),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
                var takes = com.killclaude.items.tool.HookAim.find(player, com.killclaude.items.tool.HookAim.anchorsNear(player.level(), eye, 40));
                check("the hook takes the anchor " + beside + " beside the crosshair", takes != null && anchor.equals(takes.pos()) && anchor.equals(line.getBlockPos()) && viewNow.equals("shoulder"),
                        "takes " + (takes == null ? null : takes.pos()) + ", looks at " + line.getBlockPos() + " in " + viewNow);
            });
        }
        press(buttons, "player/clear_inv", 5);
        key("v");
        sees("first_person", "in the end");
        then(1, player -> closeUp = false);
    }

    /** The view over the shoulder beside a physics object: the crosshair sits on it, and the camera stays out of it. */
    static void bodies(Map<String, PlacedButton> buttons) {
        stand(Yards.PROP_DROP.getX() + 7.5, Yards.PROP_DROP.getZ() + 0.5, 90);
        press(buttons, "physics/clear_bodies", 5);
        press(buttons, "physics/big_crate", 5);
        then(60, player -> closeUp = true);
        key("v");
        then(30, player -> look(player, crate(player)));
        then(5, player -> {
            double far = crate(player).distanceTo(player.getEyePosition());
            check("the crosshair is on the crate", aimNow > far - 2 && aimNow < far + 1, aimNow + " of " + far);
        });
        // With their back to it.
        then(30, player -> {
            Vec3 at = crate(player);
            player.teleportTo(player.serverLevel(), at.x + 1.6, Playground.STAND_Y, at.z, Set.of(), -90, 0);
        });
        then(5, player -> check("the camera stays out of the crate", viewNow.equals("shoulder") && cameraNow < 1.8, cameraNow + " from the eyes"));
        then(40, player -> player.teleportTo(player.serverLevel(), player.getX() + 6, Playground.STAND_Y, player.getZ(), Set.of(), -90, 0));
        then(5, player -> check("and goes back out", cameraNow > 2.4, cameraNow + " from the eyes"));
        key("v");
        press(buttons, "physics/clear_bodies", 5);
        then(1, player -> closeUp = false);
    }

    /** Tool Use from behind: the crosshair looks through the crate that is held, and a throw goes to what it is on. */
    static void tool(Map<String, PlacedButton> buttons) {
        stand(Yards.PROP_DROP.getX() + 5.5, Yards.PROP_DROP.getZ() + 0.5, 90);
        press(buttons, "physics/clear_bodies", 5);
        press(buttons, "physics/tool_use", 10);
        press(buttons, "physics/crate", 40);
        then(5, player -> closeUp = true);
        key("v");
        then(20, player -> look(player, crate(player)));
        then(10, player -> com.killclaude.combat.arsenal.ActionServer.onInput(new com.killclaude.combat.arsenal.ArsenalInputPayload(true, true), player));
        java.util.UUID[] held = {null};
        then(5, player -> {
            held[0] = com.killclaude.physics.GrabController.held(player);
            check("Tool Use takes a crate from behind", held[0] != null && viewNow.equals("shoulder"), viewNow);
        });
        // Off to one side of where they stand, and with nothing there: only the line counts.
        Vec3[] mark = {null};
        then(40, player -> {
            mark[0] = player.getEyePosition().add(-10, 1, 4);
            look(player, mark[0]);
        });
        then(25, player -> check("the crosshair looks through what is held", aimNow > com.killclaude.physics.PhysicsTuning.HOLD_DISTANCE + 3, aimNow + " from the eyes"));
        then(5, player -> {
            com.killclaude.combat.arsenal.ActionServer.onInput(new com.killclaude.combat.arsenal.ArsenalInputPayload(false, true), player);
            com.killclaude.combat.arsenal.ActionServer.onInput(new com.killclaude.combat.arsenal.ArsenalInputPayload(false, false), player);
            com.killclaude.combat.arsenal.ActionServer.onInput(new com.killclaude.combat.arsenal.ArsenalInputPayload(true, false), player);
        });
        double[] nearest = {99};
        for (int i = 0; i < 16; i++) {
            then(1, player -> {
                Vec3 at = held[0] == null ? null : SableBridge.position(player.serverLevel(), held[0]);
                if (at != null && mark[0] != null) nearest[0] = Math.min(nearest[0], at.subtract(mark[0]).horizontalDistance());
            });
        }
        then(5, player -> check("a throw goes to what the crosshair is on", nearest[0] < 1.0, String.format("%.2f blocks beside it", nearest[0])));
        key("v");
        press(buttons, "physics/clear_bodies", 5);
        press(buttons, "player/clear_inv", 5);
        then(1, player -> closeUp = false);
    }

    private static Vec3 crate(ServerPlayer player) {
        return SableBridge.bodies(player.serverLevel()).stream().map(SableBridge.Body::position)
                .min(Comparator.comparingDouble(at -> at.distanceToSqr(Vec3.atCenterOf(Yards.PROP_DROP)))).orElse(Vec3.ZERO);
    }

    /** Nearest first. */
    private static List<LivingEntity> targets(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(60), TargetRange::isTarget).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player))).toList();
    }

    private static boolean fighting(ServerPlayer player) {
        return !player.serverLevel().getEntitiesOfClass(BossEntity.class, player.getBoundingBox().inflate(60)).isEmpty();
    }

    private static void stand(double x, double z, float yaw) {
        then(10, player -> {
            player.setGameMode(GameType.ADVENTURE);
            player.teleportTo(player.serverLevel(), x, Playground.STAND_Y, z, yaw, 0);
        });
    }

    private static void key(String key) {
        then(3, player -> walk = key);
        then(12, player -> walk = "");
    }

    private static void sees(String view, String when) {
        then(2, player -> check("view: " + when, viewNow.equals(view), viewNow));
    }

    private static void film(Kind kind, int ticks) {
        then(8, player -> Films.play(player, kind));
        sees("film", kind + " runs");
        then(ticks, player -> {});
        sees("first_person", kind + " ends");
    }
}
