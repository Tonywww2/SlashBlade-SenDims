package com.tonywww.slashblade_sendims.tutorial;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.items.EstusFlask;
import com.tonywww.slashblade_sendims.client.guide.GuideRuntime;
import com.tonywww.slashblade_sendims.mixin.tutorial.NetworkView;
import com.tonywww.slashblade_sendims.mixin.tutorial.NetworkSearch;
import appeng.client.gui.me.common.RepoSlot;
import earth.terrarium.adastra.common.blockentities.machines.CoalGeneratorBlockEntity;
import com.tonywww.slashblade_sendims.guide.GuideApi;
import dev.ftb.mods.ftblibrary.ui.ScreenWrapper;
import dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import top.theillusivec4.curios.api.CuriosApi;
import appeng.api.stacks.AEItemKey;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.tracen.umapyoi.api.UmapyoiAPI;
import java.util.Set;
import java.util.function.Predicate;

/** Custom predicates run only while their step is being evaluated by SenDims. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Lessons {
    private static int parryVersion = -1, artVersion = -1, markVersion = -1;
    private static int zoomVersion = -1;
    public static void foundContainer() { markVersion = GuideRuntime.version(); }
    public static void questZoomed() { zoomVersion = GuideRuntime.version(); }
    static void feedback(boolean parry) {
        if (parry) parryVersion = GuideRuntime.version();
        else artVersion = GuideRuntime.version();
    }

    private static Screen screen() { return Minecraft.getInstance().screen; }
    private static QuestScreen book() {
        return screen() instanceof ScreenWrapper w && w.getGui() instanceof QuestScreen q ? q : null;
    }
    private static boolean isScreen(String... names) {
        if (screen() == null) return false;
        Object shown = screen();
        // supermartijn642's core lib wraps its GUIs, so the screen itself is always a WidgetScreen.
        if (shown.getClass().getSimpleName().equals("WidgetScreen")) {
            try {
                shown = shown.getClass().getMethod("getWidget").invoke(shown);
            } catch (ReflectiveOperationException e) {
                return false;
            }
        }
        for (Class<?> c = shown.getClass(); c != null; c = c.getSuperclass())
            for (String n : names) if (c.getSimpleName().equals(n)) return true;
        return false;
    }
    private static String id(ItemStack stack) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }
    private static ISlashBladeState blade(ItemStack stack) {
        return stack.getCapability(ItemSlashBlade.BLADESTATE).orElse(null);
    }
    private static void register(String name, Predicate<Player> test) {
        GuideApi.registerCondition("sdbf:" + name, test);
    }
    private static void window(String name, String... classes) {
        register(name, p -> isScreen(classes));
    }
    private static void realm(String name, String dimension) {
        register(name, p -> p.level().dimension().location().toString().equals(dimension));
    }
    private static boolean equipped(Player p, String item) {
        return CuriosApi.getCuriosInventory(p)
            .map(inv -> inv.isEquipped(stack -> item.equals(id(stack)))).orElse(false);
    }
    private static int count(Player p, String item) {
        int n = 0;
        for (var stack : p.getInventory().items)
            if (!stack.isEmpty() && id(stack).equals(item)) n += stack.getCount();
        return n;
    }
    // Only count items the player has taken, never the anvil preview. A used book is
    // consumed, so an already enchanted helmet also satisfies the crafting step.
    private static boolean hasSpaceGear(Player player, boolean allowBook) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !stack.hasTag()) continue;
            if ((allowBook && stack.is(Items.ENCHANTED_BOOK) || stack.canEquip(EquipmentSlot.HEAD, player))
                    && AutoRules.spaceBreathing(stack)) return true;
        }
        return false;
    }
    private static void machineInput(String name, Predicate<String> matches) {
        register(name, p -> {
            if (!(screen() instanceof AbstractContainerScreen<?> gui)) return false;
            for (var slot : gui.getMenu().slots) {
                if (slot.container != p.getInventory() && slot.hasItem() && matches.test(id(slot.getItem())))
                    return true;
            }
            return false;
        });
    }

    private static void routes() {
        realm("overworld", "minecraft:overworld");
        realm("deep_one", "sdbf:deep_realm_level_1");
        realm("deep_two", "sdbf:deep_realm_level_2");
        realm("twilight", "twilightforest:twilight_forest");
        realm("midnight", "midnight:the_midnight");
        realm("end_realm", "minecraft:the_end");
        realm("bumble", "the_bumblezone:the_bumblezone");
        realm("moon", "ad_astra:moon");
        realm("abydos", "sgjourney:abydos");
        realm("titan", "titan_moon:titan");
        register("night", p -> p.level().isNight());
        register("petals", p -> equipped(p, "slashblade_sendims:blessing_petals"));
        register("nectar", p -> equipped(p, "slashblade_sendims:the_nectar_quest"));
        register("active_rift", p -> {
            var stack = p.getMainHandItem();
            return id(stack).equals("midnight:rift_placer") && stack.hasTag()
                && stack.getTag().getBoolean("sdbf.midnight");
        });
        register("terra_rod", p -> {
            String rod = id(p.getMainHandItem());
            return rod.startsWith("confluence:") && (rod.endsWith("_fishing_pole") ||
                rod.endsWith("_fishing_rod") || rod.endsWith("_fishing_hook"));
        });
        register("fishing", p -> p.fishing != null);
        register("terra_crate", p -> {
            String crate = id(p.getMainHandItem());
            return crate.startsWith("confluence:") && crate.endsWith("_crate");
        });
        window("angler", "AnglerDialogScreen");
        register("health_up", new Change() {
            long value(Player p) { return Float.floatToIntBits(p.getMaxHealth()); }
            boolean changed(long now) { return now > before; }
        });

        // Wormhole also has a CoalGeneratorScreen, with a different slot layout.
        register("generator", p -> screen() != null && screen().getClass().getName()
            .equals("earth.terrarium.adastra.client.screens.machines.CoalGeneratorScreen"));
        register("generator_burning", p -> screen() instanceof AbstractContainerScreen<?> gui
                && gui.getMenu().slots.size() > 1 && gui.getMenu().getSlot(1).container instanceof CoalGeneratorBlockEntity generator
                && generator.cookTime() > 0);
        window("electric_furnace", "EtrionicBlastFurnaceScreen");
        window("refinery", "FuelRefineryScreen");
        window("loader", "OxygenLoaderScreen");
        window("inscriber", "InscriberScreen");
        window("scanner", "ScannerContainerScreen");
        window("dhd", "MilkyWayDHDScreen");
        window("target_screen", "TargetDeviceScreen");
        window("forging", "ForgingPadScreen");
        window("astral", "AstralScreen");
        window("thermo_plant", "ThermopneumaticProcessingPlantScreen");
        window("mixer", "FluidMixerScreen");
        // The loader/refinery may move a filled bucket straight to the empty-bucket output.
        register("bucket_returned", new Change() {
            long value(Player p) {
                if (!(screen() instanceof AbstractContainerScreen<?> gui) || gui.getMenu().slots.size() <= 2)
                    return Long.MIN_VALUE;
                var output = gui.getMenu().getSlot(2).getItem();
                return output.is(Items.BUCKET) ? output.getCount() : 0;
            }
            boolean changed(long now) {
                boolean grew = now > before;
                before = now;
                return grew;
            }
        });
        machineInput("iron_input", "minecraft:iron_ingot"::equals);
        machineInput("carbon_input", item -> item.equals("minecraft:coal") || item.equals("minecraft:charcoal"));
        machineInput("logic_press", "ae2:logic_processor_press"::equals);
        machineInput("gold_input", "minecraft:gold_ingot"::equals);
        machineInput("scan_module", item -> item.startsWith("scannable:") && item.endsWith("_module")
            && !item.equals("scannable:range_module") && !item.equals("scannable:blank_module"));
        register("two_dust", p -> count(p, "nuclearcraft:charcoal_dust") >= 2);
        register("more_iron", new Change() {
            long value(Player p) { return count(p, "pneumaticcraft:ingot_iron_compressed"); }
            boolean changed(long now) { return now > before; }
        });
        register("space_book_or_helmet", p -> hasSpaceGear(p, true));
        register("space_helmet_owned", p -> hasSpaceGear(p, false));
        register("space_helmet", p -> AutoRules.spaceBreathing(p.getItemBySlot(EquipmentSlot.HEAD)));
        register("target_saved", new Predicate<>() {
            private int version = -1;
            private BlockPos position;
            private String dimension;

            @Override
            public boolean test(Player p) {
                if (version != GuideRuntime.version()) {
                    version = GuideRuntime.version();
                    position = p.blockPosition();
                    dimension = p.level().dimension().location().toString();
                }
                if (screen() != null) return false;
                return saved(p.getMainHandItem()) || saved(p.getOffhandItem());
            }

            private boolean saved(ItemStack stack) {
                String item = id(stack);
                if (!item.equals("wormhole:target_device") && !item.equals("wormhole:advanced_target_device")) return false;
                var tag = stack.getTag();
                if (tag == null) return false;
                int count = Math.min(tag.size(), tag.getInt("targetCount"));
                for (int i = 0; i < count; i++) {
                    var target = tag.getCompound("target" + i);
                    if (dimension.equals(target.getString("dimension")) && position.getX() == target.getInt("x")
                            && position.getY() == target.getInt("y") && position.getZ() == target.getInt("z")) return true;
                }
                return false;
            }
        });
        register("battery_change", new Change() {
            long value(Player p) {
                var stack = p.getMainHandItem();
                if (!id(stack).equals("integrateddynamics:energy_battery")) return Long.MIN_VALUE;
                // Integrated Dynamics stores the toggle in damage, independently of charge.
                return stack.getDamageValue();
            }
        });
        register("scanner_used", p -> {
            var item = p.getMainHandItem();
            return id(item).equals("scannable:scanner") && p.getCooldowns().isOnCooldown(item.getItem());
        });
    }

    // Reset baselines at every entry, including rollback, reconnect and replay.
    private abstract static class Change implements Predicate<Player> {
        int version = -1;
        long before;
        abstract long value(Player p);
        boolean changed(long now) { return now != before; }
        public final boolean test(Player p) {
            int current = GuideRuntime.version();
            long now = value(p);
            if (now == Long.MIN_VALUE) return false;
            if (version != current) {
                before = now;
                version = current;
                return false;
            }
            return changed(now);
        }
    }
    private static void combo(String name, String... ids) {
        Set<String> expected = Set.of(ids);
        register(name, new Change() {
            boolean matches;
            long value(Player p) {
                var state = blade(p.getMainHandItem());
                if (state == null || screen() != null) return Long.MIN_VALUE;
                var seq = state.getComboSeq();
                matches = seq != null && seq.getNamespace().equals("slashblade") && expected.contains(seq.getPath());
                return state.getLastActionTime();
            }
            boolean changed(long now) { return now != before && matches; }
        });
    }

    private static void certificate(String field) {
        register(field, new Change() {
            long value(Player p) {
                int total = 0;
                boolean found = false;
                for (var stack : p.getInventory().items) {
                    if (stack.isEmpty() || !id(stack).equals("slashblade_sendims:deeprealm_certificate")) continue;
                    found = true;
                    CompoundTag tag = stack.getTagElement("deeprealm");
                    if (tag != null) total += tag.getInt(field);
                }
                return found ? total : Long.MIN_VALUE;
            }
            boolean changed(long now) { return now > before; }
        });
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> {
            routes();
            register("inventory", p -> screen() instanceof InventoryScreen);
            // 采集发生在补种步骤之前，玩家可能已经种好了。只认新种下的竹笋，
            // 不把岛上原有的成竹、采收后留下的一节竹干算成补种。
            register("bamboo_replanted", new Predicate<>() {
                private BlockPos shoot;
                private int version = -1, checked;

                @Override
                public boolean test(Player p) {
                    int current = GuideRuntime.version();
                    if (version != current) {
                        version = current;
                        shoot = null;
                    } else if (p.tickCount - checked >= 0 && p.tickCount - checked < 4) return false;
                    checked = p.tickCount;
                    var level = p.level();
                    // 复核上次发现的竹笋，减少客户端预测放置随即回滚造成的误判。
                    if (shoot != null && level.hasChunkAt(shoot)) {
                        var state = level.getBlockState(shoot);
                        if ((state.is(Blocks.BAMBOO_SAPLING) || state.is(Blocks.BAMBOO))
                                && level.getBlockState(shoot.below()).is(BlockTags.BAMBOO_PLANTABLE_ON)) return true;
                    }
                    shoot = null;
                    var center = p.blockPosition();
                    for (var pos : BlockPos.betweenClosed(center.offset(-5, -3, -5), center.offset(5, 3, 5))) {
                        if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.BAMBOO_SAPLING)
                                && level.getBlockState(pos.below()).is(BlockTags.BAMBOO_PLANTABLE_ON)) {
                            shoot = pos.immutable();
                            break;
                        }
                    }
                    return false;
                }
            });
            register("found", p -> markVersion == GuideRuntime.version());
            register("quest_book", p -> book() != null);
            // Certain Questing Additions animates the visible button size without updating getZoom().
            // Keep the actual scale as a fallback for alternate zoom controls.
            Change mapScale = new Change() {
                long value(Player p) {
                    QuestScreen map = book();
                    return map == null || map.isViewingQuest() ? Long.MIN_VALUE
                            : Double.doubleToLongBits(map.getQuestButtonSize());
                }
            };
            register("zoom", p -> zoomVersion == GuideRuntime.version() || mapScale.test(p));
            register("trade", p -> screen() instanceof MerchantScreen);
            register("offers_changed", new Change() {
                long value(Player p) {
                    if (!(screen() instanceof MerchantScreen trade)) return Long.MIN_VALUE;
                    var offers = trade.getMenu().getOffers();
                    if (offers.isEmpty()) return Long.MIN_VALUE;
                    // Trade Refresh reopens the menu even if the new offers are identical.
                    int hash = trade.getMenu().containerId;
                    for (var offer : offers) {
                        hash = 31 * hash + offer.getBaseCostA().getCount();
                        hash = 31 * hash + offer.getResult().getItem().hashCode();
                        hash = 31 * hash + java.util.Objects.hashCode(offer.getResult().getTag());
                    }
                    return hash;
                }
            });
            window("ae", "MEStorageScreen");
            register("ae_sample", p -> {
                if (!(screen() instanceof AbstractContainerScreen<?> gui) || !(gui instanceof NetworkView terminal)) return false;
                var repo = terminal.sdbf$getRepo();
                if (repo == null || repo.getSearchString() == null || repo.getSearchString().isBlank()) return false;
                // Repo.size() excludes empty cells in the pinned row. Follow the actual powered viewport.
                for (var slot : gui.getMenu().slots) {
                    if (!(slot instanceof RepoSlot cell)) continue;
                    var entry = cell.getEntry();
                    if (entry != null && entry.getStoredAmount() > 0 && entry.getWhat() instanceof AEItemKey item
                            && item.getItem() == Items.STICK && ((NetworkSearch) repo).sdbf$getSearch().matches(entry)) return true;
                }
                return false;
            });
            window("research", "ResearchTableScreen");
            window("holo", "HoloGui");
            window("goddess", "ThreeGoddessScreen");
            window("train", "TrainingFacilityScreen");
            window("study", "SkillLearningScreen");
            window("register", "RetireRegisterScreen");
            window("factor", "FactorDecomposeScreen");
            window("goblin", "GoblinTinkererDialogScreen");
            window("reforge", "NPCReforgeScreen");
            window("dialog", "NPCDialogScreen", "NPCTradeScreen", "GoblinTinkererDialogScreen");
            window("curios", "CuriosScreen", "CuriosScreenBase");
            register("soul", p -> {
                ItemStack soul = UmapyoiAPI.getUmaSoul(p);
                return soul != null && !soul.isEmpty();
            });
            register("blade", p -> blade(p.getMainHandItem()) != null);
            register("armor_input", p -> {
                if (!(screen() instanceof AbstractContainerScreen<?> s) || s.getMenu().slots.isEmpty()) return false;
                var target = s.getMenu().getSlot(0).getItem();
                return target.getItem() instanceof ArmorItem || id(target).startsWith("geotetraarmor:");
            });
            register("broken_bamboo", p -> {
                for (var stack : p.getInventory().items) {
                    if (!id(stack).equals("slashblade:slashblade_silverbamboo")) continue;
                    var state = blade(stack);
                    if (state != null && state.isBroken()) return true;
                }
                return false;
            });
            register("nurse_health", p -> p.getMaxHealth() > 20.0f);
            register("parry", p -> parryVersion == GuideRuntime.version());
            register("art", p -> artVersion == GuideRuntime.version());
            combo("a1", "combo_a1");
            combo("a3", "combo_a3");
            // B counts once the blade is sheathed: either after stopping early (hit 1 has its own state), or after all seven hits.
            combo("b", "combo_b1_end3", "combo_b_end3", "combo_b7_end");
            combo("c", "combo_c");
            combo("upper", "upperslash", "upperslash_jump");
            combo("rapid", "rapid_slash", "rapid_slash_quick");
            combo("fall", "aerial_cleave", "aerial_cleave_loop", "aerial_cleave_landing");
            combo("air_a", "aerial_rave_a3");
            combo("air_b", "aerial_rave_b3", "aerial_rave_b4");
            certificate("rank");
            certificate("health_progress");
            certificate("damage_rate_progress");
            register("flask", p -> EstusFlask.bestCarriedBy(p) != null);
            register("flask_used", new Change() {
                long value(Player p) {
                    var flask = EstusFlask.bestCarriedBy(p);
                    if (flask == null) return Long.MIN_VALUE;
                    return p.getCooldowns().isOnCooldown(flask) ? 1 : 0;
                }
                boolean changed(long now) {
                    if (now == 0) before = 0;
                    return now == 1 && before == 0;
                }
            });
            register("arts_sphere", p -> {
                if (!(screen() instanceof AbstractContainerScreen<?> gui) || gui.getMenu().slots.isEmpty()) return false;
                var sphere = gui.getMenu().getSlot(0).getItem();
                return id(sphere).equals("slashblade:proudsoul_sphere") && sphere.hasTag()
                        && !sphere.getTag().getList("item_list", Tag.TAG_STRING).isEmpty();
            });
            register("anvil_blade", p -> screen() instanceof AbstractContainerScreen<?> gui
                    && gui.getMenu() instanceof AnvilMenu menu && blade(menu.getSlot(0).getItem()) != null);
            register("refine_preview", p -> {
                if (!(screen() instanceof AbstractContainerScreen<?> s && s.getMenu() instanceof AnvilMenu menu)) return false;
                var from = blade(menu.getSlot(0).getItem());
                var result = blade(menu.getSlot(2).getItem());
                return from != null && result != null && result.getRefine() > from.getRefine();
            });
        });
    }
}
