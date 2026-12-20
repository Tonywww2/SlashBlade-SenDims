package com.tonywww.slashblade_sendims.tutorial;

import com.tonywww.slashblade_sendims.api.leader.LeaderApi;
import com.tonywww.slashblade_sendims.client.guide.JeiGuideAdapter;
import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchScreen;

import java.lang.reflect.Field;
import java.util.*;
import static com.tonywww.slashblade_sendims.tutorial.AutoRules.*;
import static com.tonywww.slashblade_sendims.tutorial.AutoClient.*;

/** Screen, crosshair and held-item edges; skips all completed/unlocked watches to minimize per-tick overhead. */
final class AutoContext {
    private static final Minecraft MC = Minecraft.getInstance();
    private static final TagKey<Block> CORRUPTION_BLOCKS = TagKey.create(Registries.BLOCK, new ResourceLocation("confluence", "corruption_blocks"));
    private static final TagKey<Block> CRIMSON_BLOCKS = TagKey.create(Registries.BLOCK, new ResourceLocation("confluence", "crimson_blocks"));

    private static final int[] ENTITY_WATCH = {
        VILLAGER_PICKUP, TOWN_GUIDE, TOWN_NURSE, TOWN_GOBLIN, ANGLER_DAILY, SKELETRON, BLADE_LEADER
    };
    private static final int[] BLOCK_WATCH = {
        SPAWNER, ANVIL_REFINE, SHIMMER, EVIL_BIOME, LIFE_CRYSTAL, CLOUD_MINER, AETHER_PORTAL,
        METEORITE_PONDER, LUNAR_METEORITE, STARGATE_DIAL, ABYDOS, PRESSURE_STEEL, MAHJONG_ALTAR
    };
    private static final int[] HELD_WATCH = {
        BLADE_MOVES, BLADE_SUMMON, BLADE_SOUL, SOUL_EXTRACTION
    };

    private static Field field(Class<?> cls, String key) {
        for (Class<?> type = cls; type != null; type = type.getSuperclass()) try {
            var f = type.getDeclaredField(key);
            return f.trySetAccessible() ? f : null;
        } catch (ReflectiveOperationException ignored) {}
        return null;
    }

    private static Object get(Field f, Object o) {
        try { return f == null ? null : f.get(o); }
        catch (IllegalAccessException ignored) { return null; }
    }

    static boolean typing() {
        return MC.screen != null && net.minecraftforge.fml.ModList.get().isLoaded("jei") && JeiGuideAdapter.typing();
    }

    static void reset() {}

    private static boolean anyNeeded(int[] guides) {
        for (int n : guides) if (needsWatch(n)) return true;
        return false;
    }

    private static boolean has(LocalPlayer p, String name) {
        for (var s : p.getInventory().items) if (name.equals(id(s))) return true;
        return false;
    }

    private static boolean isChestLike(Screen screen, AbstractContainerMenu menu) {
        if (menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu) return true;
        String cls = screen.getClass().getSimpleName();
        return cls.contains("ChestScreen") || cls.contains("BarrelScreen") || cls.equals("StorageScreen");
    }

    static Set<Integer> current(LocalPlayer p, Screen screen, Screen last) {
        Set<Integer> r = new HashSet<>();
        if (screen != null) {
            if (screen instanceof AbstractContainerScreen<?> container) {
                var menu = container.getMenu();
                if (needsWatch(FIND_ITEMS) && ready.contains(TIMER_WORLD_5M) && isChestLike(screen, menu)) {
                    r.add(FIND_ITEMS);
                }
                if (screen instanceof CraftingScreen) {
                    if (needsWatch(TETRA_ARMOR) && ready.contains(TIMER_TOFU_2M)) r.add(TETRA_ARMOR);
                } else if (screen instanceof WorkbenchScreen) {
                    workbench(p, menu, r);
                }
            }
            if (needsWatch(QUEST_BOOK) && screen instanceof ScreenWrapper wrapper && wrapper.getGui() instanceof QuestScreen) {
                r.add(QUEST_BOOK);
            }
            if (needsWatch(COAL_POWER) && screen.getClass().getName().equals("earth.terrarium.adastra.client.screens.machines.CoalGeneratorScreen")) {
                r.add(COAL_POWER);
            }
            for (Class<?> cls = screen.getClass(); cls != null; cls = cls.getSuperclass()) {
                switch (cls.getSimpleName()) {
                    case "BonsaiPotScreen" -> { if (needsWatch(BONSAI_POT)) r.add(BONSAI_POT); }
                    case "BreederScreen" -> { if (needsWatch(BREEDER)) r.add(BREEDER); }
                    case "PlatformBuildScreen", "PlatformBuilderScreen" -> { if (needsWatch(INDUSTRIAL_PLATFORM)) r.add(INDUSTRIAL_PLATFORM); }
                    case "ContainerScreenTerminalStorage" -> { if (needsWatch(STORAGE_TERMINAL)) r.add(STORAGE_TERMINAL); }
                    case "MEStorageScreen" -> { if (needsWatch(AE_ACCESS)) r.add(AE_ACCESS); }
                    case "ResearchTableScreen" -> { if (needsWatch(BLADE_RESEARCH)) r.add(BLADE_RESEARCH); }
                    case "ThreeGoddessScreen" -> {
                        if (needsWatch(UMA_GODDESS_PONDER)) r.add(UMA_GODDESS_PONDER);
                        if (needsWatch(UMA_GODDESS)) r.add(UMA_GODDESS);
                    }
                    case "TrainingFacilityScreen" -> { if (needsWatch(UMA_TRAINING)) r.add(UMA_TRAINING); }
                    case "SkillLearningScreen" -> { if (needsWatch(UMA_SKILL)) r.add(UMA_SKILL); }
                    case "RetireRegisterScreen" -> { if (needsWatch(UMA_FINALIZE)) r.add(UMA_FINALIZE); }
                    case "FactorDecomposeScreen" -> { if (needsWatch(UMA_FACTORS)) r.add(UMA_FACTORS); }
                    case "NPCDialogScreen" -> {
                        if (needsWatch(TOWN_MERCHANT)) {
                            Object i = get(field(cls, "entityId"), screen);
                            if (i instanceof Integer eid) {
                                Entity ent = p.level().getEntity(eid);
                                if (ent != null && "confluence:merchant".equals(entity(ent))) r.add(TOWN_MERCHANT);
                            }
                        }
                    }
                    case "EtrionicBlastFurnaceScreen" -> { if (needsWatch(ELECTRIC_STEEL)) r.add(ELECTRIC_STEEL); }
                    case "FuelRefineryScreen" -> { if (needsWatch(ROCKET_FUEL)) r.add(ROCKET_FUEL); }
                    case "InscriberScreen" -> { if (needsWatch(AE_INSCRIBER)) r.add(AE_INSCRIBER); }
                    case "ScannerContainerScreen" -> { if (needsWatch(SCANNER)) r.add(SCANNER); }
                    case "TargetDeviceScreen" -> { if (needsWatch(WORMHOLE_COORDS)) r.add(WORMHOLE_COORDS); }
                    default -> {}
                }
            }
            return r;
        }

        // Held-item checks (skipped entirely once all held-item guides are done/unlocked).
        if (anyNeeded(HELD_WATCH)) {
            checkHeld(p.getMainHandItem(), r);
            checkHeld(p.getOffhandItem(), r);
        }

        // Entity & block crosshair checks (skipped entirely when no corresponding guide needs watching).
        boolean watchEntity = anyNeeded(ENTITY_WATCH);
        boolean watchBlock = anyNeeded(BLOCK_WATCH);
        if (!watchEntity && !watchBlock) return r;

        var hit = MC.hitResult;
        if (watchBlock && needsWatch(SHIMMER) && (hit == null || hit.getType() == HitResult.Type.MISS)) {
            var eye = p.getEyePosition();
            hit = p.level().clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(5)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, p));
        }
        if (watchEntity && hit instanceof EntityHitResult e) {
            entityTarget(e.getEntity(), r);
        } else if (watchBlock && hit instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) {
            blockTarget(p, b.getBlockPos(), r);
        }
        return r;
    }

    private static void workbench(LocalPlayer p, AbstractContainerMenu menu, Set<Integer> r) {
        if (needsWatch(TETRA_ARMOR) && ready.contains(TIMER_TOFU_2M)) r.add(TETRA_ARMOR);
        if (needsWatch(HOLOSPHERE) && has(p, "tetra:holo")) r.add(HOLOSPHERE);
        if (!needsWatch(PNEUMATIC_ARMOR) || menu.slots.isEmpty()) return;
        ItemStack s = menu.getSlot(0).getItem();
        String key = id(s);
        if (s.getItem() instanceof ArmorItem || key.startsWith("geotetraarmor:")) {
            String part = s.getItem() instanceof ArmorItem armor ? armor.getType().getName()
                : key.substring(key.lastIndexOf('_') + 1);
            if (has(p, "pneumaticcraft:pneumatic_" + part) || key.equals("pneumaticcraft:pneumatic_" + part)) {
                r.add(PNEUMATIC_ARMOR);
            }
        }
    }

    private static void checkHeld(ItemStack stack, Set<Integer> r) {
        if (stack.isEmpty() || !blade(stack)) return;
        if (needsWatch(BLADE_MOVES)) r.add(BLADE_MOVES);
        if (needsWatch(BLADE_SUMMON) && hasPowerBlade(stack)) r.add(BLADE_SUMMON);
        if (needsWatch(BLADE_SOUL) && hasThousandKillBlade(stack)) r.add(BLADE_SOUL);
        if (needsWatch(SOUL_EXTRACTION) && learned(BLADE_SOUL) && canExtractSoul(stack)) r.add(SOUL_EXTRACTION);
    }

    private static String entity(Entity e) {
        return String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
    }

    private static void entityTarget(Entity e, Set<Integer> r) {
        if (e == null) return;
        if (needsWatch(VILLAGER_PICKUP) && e instanceof Villager) r.add(VILLAGER_PICKUP);
        switch (entity(e)) {
            case "confluence:guide" -> { if (needsWatch(TOWN_GUIDE)) r.add(TOWN_GUIDE); }
            case "confluence:nurse" -> { if (needsWatch(TOWN_NURSE)) r.add(TOWN_NURSE); }
            case "confluence:goblin_tinkerer" -> { if (needsWatch(TOWN_GOBLIN)) r.add(TOWN_GOBLIN); }
            case "confluence:angler" -> { if (needsWatch(ANGLER_DAILY)) r.add(ANGLER_DAILY); }
            case "confluence:old_man" -> { if (needsWatch(SKELETRON)) r.add(SKELETRON); }
            default -> {}
        }
        if (needsWatch(BLADE_LEADER) && e instanceof LivingEntity living && LeaderApi.isLeader(living)) {
            r.add(BLADE_LEADER);
        }
    }

    private static void blockTarget(LocalPlayer p, BlockPos pos, Set<Integer> r) {
        var state = p.level().getBlockState(pos);
        String k = String.valueOf(ForgeRegistries.BLOCKS.getKey(state.getBlock()));

        if (needsWatch(ANVIL_REFINE) && state.is(BlockTags.ANVIL)) r.add(ANVIL_REFINE);
        if (needsWatch(EVIL_BIOME) && (state.is(CORRUPTION_BLOCKS) || state.is(CRIMSON_BLOCKS)
                || k.equals("confluence:demon_altar") || k.equals("confluence:crimson_altar")
                || k.equals("confluence:shadow_orb") || k.equals("confluence:crimson_heart"))) {
            r.add(EVIL_BIOME);
        }
        if ((needsWatch(STARGATE_DIAL) || needsWatch(ABYDOS)) && isStargateId(k)) {
            if (needsWatch(STARGATE_DIAL)) r.add(STARGATE_DIAL);
            if (needsWatch(ABYDOS)) r.add(ABYDOS);
        } else if (needsWatch(STARGATE_DIAL) && isCartoucheId(k)) {
            r.add(STARGATE_DIAL);
        }
        if (needsWatch(PRESSURE_STEEL) && isPressureChamberBlock(k)) r.add(PRESSURE_STEEL);

        switch (k) {
            case "minecraft:spawner" -> { if (needsWatch(SPAWNER)) r.add(SPAWNER); }
            case "confluence:shimmer" -> { if (needsWatch(SHIMMER)) r.add(SHIMMER); }
            case "confluence:life_crystal_block" -> { if (needsWatch(LIFE_CRYSTAL)) r.add(LIFE_CRYSTAL); }
            case "minecraft:glowstone" -> { if (needsWatch(AETHER_PORTAL)) r.add(AETHER_PORTAL); }
            case "confluence:meteorite_ore" -> {
                if (needsWatch(METEORITE_PONDER)) r.add(METEORITE_PONDER);
                if (needsWatch(LUNAR_METEORITE)) r.add(LUNAR_METEORITE);
            }
            case "twilightforest:huge_stalk", "twilightforest:fluffy_cloud", "twilightforest:giant_cobblestone" -> {
                if (needsWatch(CLOUD_MINER) && "twilightforest:twilight_forest".equals(p.level().dimension().location().toString())) {
                    r.add(CLOUD_MINER);
                }
            }
            case "riichi_mahjong_forge:mahjong_altar" -> { if (needsWatch(MAHJONG_ALTAR)) r.add(MAHJONG_ALTAR); }
            default -> {}
        }
    }
}
