package com.tonywww.slashblade_sendims.worldgen.mega;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.LLibrary_Boss_Monster;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Harbinger_Entity;
import com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.Draugar.Elite_Draugr_Entity;
import com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.Draugar.Goals.Elite_DraugrAttackGoal;
import com.tonywww.slashblade_sendims.SBSDValues;
import com.tonywww.slashblade_sendims.api.leader.LeaderApi;
import com.tonywww.slashblade_sendims.api.leader.LeaderProfile;
import com.tonywww.slashblade_sendims.leader.SBSDLeader;
import dev.shadowsoffire.apotheosis.adventure.boss.ApothBoss;
import dev.shadowsoffire.apotheosis.adventure.boss.BossRegistry;
import dev.shadowsoffire.apotheosis.adventure.compat.GameStagesCompat.IStaged;
import dev.shadowsoffire.placebo.reload.WeightedDynamicRegistry.IDimensional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.unusual.block_factorys_bosses.entity.boss.knight.UnderworldKnightEntity;
import org.confluence.mod.common.entity.boss.QueenBee;

import java.util.Set;
import java.util.UUID;

import static com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatWaves.*;

final class MegaBoss {
    // Actual deep_realm_1 definitions. Ground fighters only, no split, flight or teleport AI.
    private static final Set<String> GROUND = Set.of("goblin_warrior", "goblin_peon", "undead_miner",
            "spore_zombie", "undead_viking", "armored_viking", "granite_golem", "rock_golem");
    private static final int[][] CROSS = {{-6,0}, {6,0}, {0,-6}, {0,6}, {-4,0}, {4,0}, {0,-4}, {0,4},
            {-3,-3}, {3,-3}, {-3,3}, {3,3}, {0,0}};

    private MegaBoss() {}

    private static Mob apoth(ServerPlayer player, MegaRoom room) {
        ServerLevel level = player.serverLevel();
        RandomSource random = RandomSource.create(seed(level, room));
        float luck = player.getLuck();
        BossRegistry registry = BossRegistry.INSTANCE;
        ApothBoss boss = registry.getRandomItem(random, luck, IDimensional.matches(level), IStaged.matches(player),
                b -> {
                    ResourceLocation key = registry.getKey(b);
                    ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(b.getEntity());
                    return key != null && key.getNamespace().equals("sdbf") && key.getPath().startsWith("deep_realm_1/")
                            && type != null && type.getNamespace().equals("confluence") && GROUND.contains(type.getPath());
                });
        if (boss == null) return null;
        // Keep Apotheosis' own rarity clamp, affixes, name and apoth.boss flag. LeaderManager sees it at join.
        return boss.createBoss(level, room.center().above(), random, luck);
    }

    static boolean spawn(ServerPlayer player, MegaRoom room, MegaRun run, CompoundTag live, String unit, String id) {
        ServerLevel level = player.serverLevel();
        if (!level.isPositionEntityTicking(room.center())) return false;
        boolean apoth = APOTH.equals(id);
        Mob mob;
        if (apoth) {
            mob = apoth(player, room);
            if (mob == null || !mob.getPersistentData().getBoolean("apoth.boss")) return false;
        } else {
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
            if (type == null || !(type.create(level) instanceof Mob created)) return false;
            mob = created;
        }
        if (mob.isPassenger() || mob.isVehicle()) return false;
        boolean leader = unit.equals("Leader") || unit.equals("Boss") && !apoth && !id.equals(room.boss());
        boolean officer = minor(unit);
        boolean arena = room.role().equals("arena") && unit.equals("Boss") && id.equals(room.boss());
        MegaCombat.bind(mob, room, unit);
        if (room.finale() && tier(unit) == 0) {
            if (room.site().equals("dock")) {
                MegaCombat.mark(mob).putInt("Flank", Integer.parseInt(unit) % 2 == 0 ? -1 : 1);
            } else if (room.site().equals("rain")) {
                MegaCombat.mark(mob).putInt("Flank", run.has("isolate_crops") ? 1 : -1);
            }
        }
        if (!apoth) {
            // Do not run random vanilla group/equipment/jockey initialization.
            if (mob instanceof Pillager pillager) {
                pillager.setCanJoinRaid(false);
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
            } else if (mob instanceof net.minecraft.world.entity.monster.Vindicator guard) {
                guard.setCanJoinRaid(false);
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            } else if (mob instanceof Skeleton || mob instanceof net.minecraft.world.entity.monster.Stray) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            } else if ((leader || officer) && mob instanceof Zombie) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            }
        }
        if (!place(level, room, mob, unit, player, arena)) return false;
        if (SAMURAI.equals(id)) {
            // Initial spawn seeds Samurai's five attack cooldowns.
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null, null);
        }
        if (mob instanceof LLibrary_Boss_Monster boss) {
            boss.setHomePos(GlobalPos.of(level.dimension(), mob.blockPosition()));
            if (mob instanceof The_Harbinger_Entity harbinger) harbinger.setIsAct(true);
        } else if (mob instanceof UnderworldKnightEntity knight) {
            // Phase -1 operates on nearby players' global no-hit state. Use the post-intro state.
            knight.setBossPhase(0);
            knight.setState("idle");
            knight.setBarVisible(true);
        }
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        if (arena) mob.restrictTo(room.center().above(), 16);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0F);
        mob.refreshDimensions();
        // The route was checked at placement time (a side aisle may bypass the
        // centre). Recheck only the final footprint after equipment / spawn hooks.
        if (!free(level, room, mob, mob.blockPosition(), mob.getBoundingBox())) return false;
        // Apotheosis registers at join; the Warden normally initializes on its first AI step.
        // Suppress only the extra Leader health modifier on these two dedicated bosses.
        boolean warden = arena && WARDEN.equals(id);
        if (warden || (arena || room.battle()) && apoth) mob.getPersistentData().putBoolean(SBSDValues.IS_INITIALIZED, true);
        live.putUUID(unit, mob.getUUID());
        if (!level.addFreshEntity(mob)) {
            live.remove(unit);
            return false;
        }
        // MobScaling and the Warden's EXTERNAL profile have already run on EntityJoinLevelEvent.
        if (warden) SBSDLeader.initializeLeader(mob, mob.getPersistentData());
        if (officer) {
            // Managed attacks and parry windows, without the captain's x6 health modifier.
            // These permanent modifiers are installed once, after the dimension's scaling.
            modify(mob, Attributes.MAX_HEALTH, .80);
            modify(mob, Attributes.ATTACK_DAMAGE, .15);
            modify(mob, Attributes.MOVEMENT_SPEED, .08);
            mob.getPersistentData().putBoolean(SBSDValues.IS_INITIALIZED, true);
            SBSDLeader.initializeLeader(mob, mob.getPersistentData());
        }
        if (leader || officer) LeaderApi.registerLeader(mob, LeaderProfile.MANAGED);
        if (mob instanceof QueenBee queen) queen.initializeSummonedCombat(player);
        if (mob instanceof NeutralMob neutral) {
            neutral.setPersistentAngerTarget(player.getUUID());
            neutral.startPersistentAngerTimer();
        }
        mob.setTarget(player);
        return true;
    }

    private static final UUID OFFICER = UUID.fromString("35db1589-3901-4d7c-9bfb-c19d02db6946");

    private static void modify(Mob mob, Attribute attribute, double value) {
        var actual = mob.getAttribute(attribute);
        if (actual != null && actual.getModifier(OFFICER) == null)
            actual.addPermanentModifier(new AttributeModifier(OFFICER, "sdbf.mega_officer", value,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    static void configureDockLeader(Entity entity) {
        CompoundTag mark = MegaCombat.mark(entity);
        if (!(entity instanceof Elite_Draugr_Entity elite) || !mark.getString("Site").equals("dock") || !mark.getBoolean("Finale")
                || !mark.getString("Unit").equals("Leader") || mark.getBoolean("Child")) return;
        if (!elite.getMainHandItem().is(Items.IRON_SWORD)) {
            elite.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        }
        // The hybrid goal swaps back to a crossbow beyond sqrt(10) blocks. Goals are rebuilt on load.
        elite.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(Elite_DraugrAttackGoal.class::isInstance).findFirst().ifPresent(goal -> {
                    elite.goalSelector.removeGoal(goal);
                    elite.goalSelector.addGoal(4, new MeleeAttackGoal(elite, 1.0, true));
                });
    }

    static boolean place(ServerLevel level, MegaRoom room, Mob mob, String unit, ServerPlayer player, boolean arena) {
        int offset = (int) (seed(level, room) & 3L);
        int rank = rank(unit);
        if (room.district() && ExpanseCombat.position(level, room, mob, unit, player)) return true;
        if (room.airside()) return level.hasChunkAt(room.center())
                && (post(level,room,mob,player,offset,rank) || aisle(level,room,mob,player,rank));
        if (room.finale() && !arena) offset = 0;
        int flank = MegaCombat.mark(mob).getInt("Flank");
        for (int i = 0; i < CROSS.length; i++) {
            int index = i < 4 ? (offset + rank + i) & 3 : i;
            int[] point = CROSS[index];
            int x = point[0], z = point[1];
            if (flank != 0 && i == 0) {
                x = 6 * flank;
                z = rank == 0 ? 0 : rank == 1 ? -3 : 3;
            } else if (arena && i < 4) {
                x = x * 3 / 2;
                z = z * 3 / 2;
            }
            BlockPos pos = room.local(x, deck(room, player) + 1, z);
            if (player.distanceToSqr(Vec3.atBottomCenterOf(pos)) < 9 || !fits(level, room, mob, pos)) continue;
            return face(mob, pos, player);
        }
        // Late arrivals may find the initial posts occupied.
        return post(level, room, mob, player, offset, rank) || aisle(level, room, mob, player, rank);
    }

    private static int deck(MegaRoom room, ServerPlayer player) {
        return room.role().equals("stair") && player.getY() - room.center().getY() >= 12 ? 16 : 0;
    }

    /** Follow the aisles, prefer opposite flanks and never spawn through a wall.
     * Test long lanes first for the crossbow, then the nearest dry L-shaped routes.
     * This is evaluated on a spawn or when a guard is stuck, never as an AI path search. */
    private static boolean post(ServerLevel level,MegaRoom room,Mob mob,ServerPlayer player,int offset,int rank){
        var floor=room.center().above(deck(room, player));
        if (!room.role().equals("stair") && level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)
                && !passage(level,room,mob,mob.getBoundingBox().move(
                        Vec3.atBottomCenterOf(floor.above()).subtract(mob.position())))) return false;
        int limit=(room.box().getXSpan()-1)/2-1;
        int reach=Math.min(limit,mob instanceof Pillager?11:7);
        int pivot=(offset+(rank==1?2:rank==2?1:rank==3?3:0))&3;
        for(int ring=reach;ring>=2;ring--){
            for(int side=0;side<4;side++){
                int d=(pivot+side)&3;
                for(int a=0;a<(ring>=4?5:3);a++){
                    int lateral=switch(a){case 1->1;case 2->-1;case 3->3;case 4->-3;default->0;};
                    int x=switch(d){case 0->ring;case 1->-lateral;case 2->-ring;default->lateral;};
                    int z=switch(d){case 0->lateral;case 1->ring;case 2->-lateral;default->-ring;};
                    BlockPos p=floor.offset(x,1,z);
                    if(player.distanceToSqr(p.getX()+.5,p.getY(),p.getZ()+.5)<6.25||!fits(level,room,mob,p))continue;
                    return face(mob, p, player);
                }
            }
        }
        return false;
    }

    private static boolean face(Mob mob, BlockPos p, ServerPlayer player) {
        float yaw = (float)Math.toDegrees(Math.atan2(player.getZ()-p.getZ()-.5, player.getX()-p.getX()-.5))-90;
        mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,yaw,0);
        mob.setYHeadRot(yaw);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.fallDistance=0;
        return true;
    }

    // A lamp, barricade or a player-built block can obstruct the usual centre.
    // Only as a fallback, try a bounded number of clear lanes on the player's own
    // deck. The lane ends at their feet, never in the next room or through a wall.
    private static boolean aisle(ServerLevel level, MegaRoom room, Mob mob, ServerPlayer player, int rank) {
        BlockPos base = player.blockPosition().atY(room.center().getY() + deck(room, player) + 1);
        int turn = (rank + (int)(level.getGameTime() / 20)) & 3;
        int reach = mob.getBbWidth() > 1.5F ? 10 : 7;
        for (int ring = reach; ring >= 3; ring -= 2) {
            for (int i = 0; i < 4; i++) {
                Direction d = Direction.from2DDataValue((turn+i)&3);
                for (int lane = 0; lane < 3; lane++) {
                    int lateral = lane == 0 ? 0 : lane == 1 ? 2 : -2;
                    BlockPos p = base.relative(d, ring).relative(d.getClockWise(), lateral);
                    if (!room.box().isInside(p) || player.distanceToSqr(Vec3.atBottomCenterOf(p)) < 9) continue;
                    AABB box = mob.getBoundingBox().move(Vec3.atBottomCenterOf(p).subtract(mob.position()));
                    if (!free(level,room,mob,p,box)) continue;
                    // Large bosses cannot fit into a player's one-wide cell. Require
                    // an open approach lane up to the rim of that cell instead.
                    int rim = Math.min(ring - 2, (int)Math.ceil((mob.getBbWidth() - 1) * .5));
                    BlockPos end = base.relative(d, rim);
                    if (lane(level,room,mob,box,end.getX()-p.getX(),end.getZ()-p.getZ()))
                        return face(mob,p,player);
                }
            }
        }
        return false;
    }

    private static boolean free(ServerLevel level, MegaRoom room, Mob mob, BlockPos p, AABB box) {
        return level.isPositionEntityTicking(p) && supported(level,room,box) && level.noCollision(mob,box)
                && level.getEntities(mob,box.inflate(.35,0,.35),Entity::isAlive).isEmpty();
    }

    static boolean fits(ServerLevel level, MegaRoom room, Mob mob, BlockPos pos) {
        AABB box = mob.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(mob.position()));
        if (!free(level,room,mob,pos,box)) return false;

        // District posts include balustrades and raised sniper decks with real stair access.
        // A flat L-shaped ray to the floor below would reject these by construction.
        if (room.district() || room.role().equals("stair")) return true;

        // Trace a full-width, dry route to the protected centre along either axis first.
        // The centre fallback must itself connect out to a spawn lane.
        int dx = room.center().getX() - pos.getX(), dz = room.center().getZ() - pos.getZ();
        // Exterior beacons can be mined. When a player has removed the lamp,
        // stop the clear lane at the near rim of the hole instead of over the void.
        if (room.airside() && !level.getBlockState(room.center()).isFaceSturdy(level, room.center(), Direction.UP)) {
            int margin=mob.getBbWidth()>1?2:1;
            if(Math.abs(dx)>=Math.abs(dz))dx-=Integer.signum(dx)*Math.min(margin,Math.abs(dx));
            else dz-=Integer.signum(dz)*Math.min(margin,Math.abs(dz));
        }
        return lane(level, room, mob, box, dx, dz);
    }

    private static boolean lane(ServerLevel level, MegaRoom room, Mob mob, AABB box, int dx, int dz) {
        boolean center = dx == 0 && dz == 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = d.getStepX(), z = d.getStepZ();
            int length = center ? 4 : dx * x + dz * z;
            if (length <= 0) continue;
            int ax = x * length, az = z * length;
            if (!passage(level, room, mob, box.expandTowards(ax, 0, az))) continue;
            if (dx == 0 || dz == 0 || passage(level, room, mob,
                    box.move(ax, 0, az).expandTowards(dx - ax, 0, dz - az))) return true;
        }
        return false;
    }

    private static boolean passage(ServerLevel level, MegaRoom room, Mob mob, AABB box) {
        // A player or another guard farther down the lane is not a permanent obstruction.
        return supported(level, room, box) && !level.getBlockCollisions(mob, box).iterator().hasNext();
    }

    private static boolean supported(ServerLevel level, MegaRoom room, AABB box) {
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX - 1e-6, box.maxY - 1e-6, box.maxZ - 1e-6);
        if (!room.box().isInside(min) || !room.box().isInside(max)
                || !level.hasChunksAt(min.offset(-2,-1,-2), max.offset(2,1,2))) return false;
        for (BlockPos foot : BlockPos.betweenClosed(min.below(), new BlockPos(max.getX(), min.getY() - 1, max.getZ()))) {
            var block = level.getBlockState(foot);
            if (!block.isFaceSturdy(level, foot, Direction.UP) || !block.getFluidState().isEmpty()) return false;
        }
        return !level.containsAnyLiquid(box);
    }
}
