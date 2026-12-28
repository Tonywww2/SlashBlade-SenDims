package com.tonywww.slashblade_sendims.registeries;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.items.BlessingPetals;
import com.tonywww.slashblade_sendims.items.TofuAccessory;
import com.tonywww.slashblade_sendims.items.AstralMedal;
import com.tonywww.slashblade_sendims.items.TheNectarQuest;
import com.tonywww.slashblade_sendims.items.BloodJade;
import com.tonywww.slashblade_sendims.items.BloodMarrow;
import com.tonywww.slashblade_sendims.items.DeepRealmCertificate;
import com.tonywww.slashblade_sendims.items.EstusFlask;
import com.tonywww.slashblade_sendims.items.IntegralComponent;
import com.tonywww.slashblade_sendims.items.StructureQuill;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.tonywww.slashblade_sendims.items.PrincipleOfSwordArts;

public class SBSDItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SenDims.MOD_ID);

    public static final RegistryObject<Item> ASTRAL_MEDAL = ITEMS.register("astral_medal", AstralMedal::new);
    public static final RegistryObject<Item> ARID_STAR_SEAL = seal("arid");
    public static final RegistryObject<Item> INFERNAL_STAR_SEAL = seal("infernal");
    public static final RegistryObject<Item> WOODLAND_STAR_SEAL = seal("woodland");
    public static final RegistryObject<Item> OCEANIC_STAR_SEAL = seal("oceanic");

    private static RegistryObject<Item> seal(String branch) {
        return ITEMS.register(branch + "_star_seal", () -> new AstralMedal.Seal(branch));
    }

    public static final RegistryObject<Item> TWILIGHT_BLADE_WARDEN_SPAWN_EGG = ITEMS.register("twilight_blade_warden_spawn_egg",
            () -> new ForgeSpawnEggItem(SBSDEntities.TWILIGHT_BLADE_WARDEN, 0x2B2440, 0x6FD3FF, new Item.Properties()));

    public static final RegistryObject<Item> DEEPREALM_CERTIFICATE = ITEMS.register("deeprealm_certificate",
            () -> new DeepRealmCertificate(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC)
            ));

    public static final RegistryObject<Item> BLESSING_PETALS = ITEMS.register("blessing_petals",
            () -> new BlessingPetals(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC)
            ));

    public static final RegistryObject<Item> THE_NECTAR_QUEST = ITEMS.register("the_nectar_quest",
            () -> new TheNectarQuest(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC)
            ));

    public static final RegistryObject<Item> PRINCIPLE_OF_SWORD_ARTS = ITEMS.register("principle_of_sword_arts",
            () -> new PrincipleOfSwordArts(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC)
            ));

    public static final RegistryObject<Item> TOFU_MINER_LANTERN = ITEMS.register("tofu_miner_lantern",
            () -> new TofuAccessory(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOFU_HUNTER_KNIFE = ITEMS.register("tofu_hunter_knife",
            () -> new TofuAccessory(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> STRUCTURE_QUILL = ITEMS.register("structure_quill",
            () -> new StructureQuill(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.UNCOMMON)
            ));
    public static final RegistryObject<Item> BLOOD_JADE = ITEMS.register("blood_jade",
            () -> new BloodJade(new Item.Properties()
                    .stacksTo(64)
                    .fireResistant()
                    .rarity(Rarity.RARE)
            ));
    public static final RegistryObject<Item> BLOOD_MARROW = ITEMS.register("blood_marrow",
            () -> new BloodMarrow(new Item.Properties()
                    .stacksTo(64)
                    .fireResistant()
                    .rarity(Rarity.RARE)
            ));

    public static final RegistryObject<Item> ESTUS_FLASK_0 = ITEMS.register("estus_flask_0",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.COMMON),
                    10, 0f, 320
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_1 = ITEMS.register("estus_flask_1",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.UNCOMMON),
                    20, 0.1f, 300
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_2 = ITEMS.register("estus_flask_2",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.UNCOMMON),
                    40, 0.2f, 280
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_3 = ITEMS.register("estus_flask_3",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.RARE),
                    80, 0.3f, 260
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_4 = ITEMS.register("estus_flask_4",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.RARE),
                    160, 0.4f, 240
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_5 = ITEMS.register("estus_flask_5",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC),
                    320, 0.5f, 220
            ));
    public static final RegistryObject<Item> ESTUS_FLASK_6 = ITEMS.register("estus_flask_6",
            () -> new EstusFlask(new Item.Properties()
                    .stacksTo(1)
                    .fireResistant()
                    .rarity(Rarity.EPIC),
                    640, 0.55f, 200
            ));

    // Only the centrifugal separator accepts this item, not Thermal's generic machine slots.
    public static final RegistryObject<Item> HEATED_COMB_AUGMENT = ITEMS.register("heated_comb_augment",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> INTEGRAL_COMPONENT_5 = ITEMS.register("integral_component_5",
            () -> new IntegralComponent(new Item.Properties()
                    .stacksTo(64)
                    .fireResistant()
                    .rarity(Rarity.RARE),
                    5.0f
            ));
    public static final RegistryObject<Item> INTEGRAL_COMPONENT_6 = ITEMS.register("integral_component_6",
            () -> new IntegralComponent(new Item.Properties()
                    .stacksTo(64)
                    .fireResistant()
                    .rarity(Rarity.EPIC),
                    6.0f
            ));

    public static final RegistryObject<Item> SATURN_STONE = ITEMS.register("saturn_stone",
            () -> new BlockItem(SBSDBlocks.SATURN_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SATURN_COBBLESTONE = ITEMS.register("saturn_cobblestone",
            () -> new BlockItem(SBSDBlocks.SATURN_COBBLESTONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SATURN_DEEPSLATE = ITEMS.register("saturn_deepslate",
            () -> new BlockItem(SBSDBlocks.SATURN_DEEPSLATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SATURN_COBBLED_DEEPSLATE = ITEMS.register("saturn_cobbled_deepslate",
            () -> new BlockItem(SBSDBlocks.SATURN_COBBLED_DEEPSLATE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SATURN_SANDSTONE = ITEMS.register("saturn_sandstone",
            () -> new BlockItem(SBSDBlocks.SATURN_SANDSTONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> POROUS_SATURN_STONE = ITEMS.register("porous_saturn_stone",
            () -> new BlockItem(SBSDBlocks.POROUS_SATURN_STONE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOUL_CRYSTAL_CLUSTER = ITEMS.register("soul_crystal_cluster",
            () -> new BlockItem(SBSDBlocks.SOUL_CRYSTAL_CLUSTER.get(), new Item.Properties()));
    public static final RegistryObject<Item> PROUD_SOUL_LOG = blockItem(SBSDBlocks.PROUD_SOUL_LOG);
    public static final RegistryObject<Item> PROUD_SOUL_LEAVES = blockItem(SBSDBlocks.PROUD_SOUL_LEAVES);
    public static final RegistryObject<Item> PROUD_SOUL_SAMPLING = blockItem(SBSDBlocks.PROUD_SOUL_SAMPLING);
    public static final RegistryObject<Item> PROUD_SOUL_ORE = blockItem(SBSDBlocks.PROUD_SOUL_ORE);
    public static final RegistryObject<Item> DEEP_PROUD_SOUL_ORE = blockItem(SBSDBlocks.DEEP_PROUD_SOUL_ORE);

    private static RegistryObject<Item> blockItem(RegistryObject<net.minecraft.world.level.block.Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);

    }
}
