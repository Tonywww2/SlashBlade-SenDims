package com.tonywww.slashblade_sendims.compat.sgjourney;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.povstalec.sgjourney.api.stargate.Stargate;
import net.povstalec.sgjourney.common.data.StargateNetwork;
import net.povstalec.sgjourney.common.data.Universe;
import net.povstalec.sgjourney.common.events.custom.StargateEvent;
import net.povstalec.sgjourney.common.sgjourney.Address;
import net.povstalec.sgjourney.common.sgjourney.AddressRegion;
import net.povstalec.sgjourney.common.sgjourney.Dialing;
import net.povstalec.sgjourney.common.sgjourney.Galaxy;
import net.povstalec.sgjourney.common.sgjourney.SpaceLocation;
import net.povstalec.sgjourney.common.sgjourney.stargate.SpawnerStargate;

/**
 * Builds a Stargate in a dialed solar system that has none.
 * Only loaded when Stargate Journey is installed (see {@link SenDims}).
 */
public final class StargateAutoGen {
    private static final ResourceLocation MILKY_WAY = new ResourceLocation("sgjourney", "milky_way");
    private static final ResourceLocation PEGASUS = new ResourceLocation("sgjourney", "pegasus");
    private static final ResourceLocation MILKY_WAY_POOL = new ResourceLocation("sgjourney", "stargate/milky_way/pedestal/stargate_pedestal");
    private static final ResourceLocation PEGASUS_POOL = new ResourceLocation("sgjourney", "stargate/pegasus/pegasus_stargate");

    private StargateAutoGen() {}

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, StargateEvent.Dial.class, StargateAutoGen::onDial);
    }

    private static void onDial(StargateEvent.Dial event) {
        // The auto-dialer only dials after a SIMULATE_ENOUGH_ENERGY attempt succeeds, so that attempt counts as a dial.
        if (!SenDimsConfig.STARGATE_AUTOGEN.get() || event.action() == Dialing.Action.SIMULATE) {
            return;
        }
        Stargate dialing = event.getStargate();
        if (dialing == null || dialing instanceof SpawnerStargate) {
            return;
        }
        MinecraftServer server = event.getServer();
        AddressRegion currentRegion = dialing.getAddressRegion();
        AddressRegion dialedRegion = resolveRegion(server, currentRegion, event.getDialedAddress());
        if (dialedRegion == null || dialedRegion.equals(currentRegion)) {
            return;
        }
        try {
            if (!hasStargate(StargateNetwork.get(server), dialedRegion.getResourceKey())) {
                StargateDialNotice.waking(dialing);
                ensureStargate(server, dialedRegion);
            }
        } catch (RuntimeException | LinkageError e) {
            SenDims.LOGGER.error("Stargate auto-generation failed for solar system {}", dialedRegion.getResourceKey().location(), e);
        }
    }

    /** Same lookup as Dialing.get7ChevronStargate / get8ChevronStargate; 9-chevron addresses name a specific gate. */
    private static AddressRegion resolveRegion(MinecraftServer server, AddressRegion currentRegion, Address address) {
        return switch (address.getType()) {
            case ADDRESS_7_CHEVRON -> Universe.get(server).getSameGalaxyAddressRegion(currentRegion, address);
            case ADDRESS_8_CHEVRON -> Universe.get(server).getAddressRegionFromExtragalacticAddress(address);
            default -> null;
        };
    }

    /**
     * Drops registered gates whose block is gone (for example after the dimension's region files were deleted), because
     * one of them makes every dial to the solar system fail. Gates are checked in dialing order up to the first usable one.
     */
    private static boolean hasStargate(StargateNetwork network, ResourceKey<AddressRegion> region) {
        for (Stargate gate : List.copyOf(network.getStargatesInRegion(region))) {
            if (!gate.checkValidity()) {
                SenDims.LOGGER.info("Stargate auto-generation: removed missing Stargate {} from solar system {}", gate.get9ChevronAddress(), region.location());
                network.removeStargate(gate);
            } else if (!gate.isObstructed()) {
                return true;
            }
        }
        return network.hasStargatesInRegion(region);
    }

    private static void ensureStargate(MinecraftServer server, AddressRegion region) {
        ResourceKey<AddressRegion> regionKey = region.getResourceKey();
        StargateNetwork network = StargateNetwork.get(server);
        List<ServerLevel> eligible = new ArrayList<>();

        for (SpaceLocation location : region.getSpaceLocations()) {
            ResourceKey<Level> dimension = location.getDimension();
            ServerLevel level = dimension == null ? null : server.getLevel(dimension);
            if (level == null) {
                continue;
            }
            // Natural gates that have not been found yet (the dialing code would search for them next).
            StargateNetwork.findStargatesInLevel(level);
            if (location.isInStargateNetwork() && !isExcluded(dimension.location())) {
                eligible.add(level);
            }
        }
        if (network.hasStargatesInRegion(regionKey) || eligible.isEmpty()) {
            return;
        }

        ServerLevel target = eligible.get(0);
        Holder<StructureTemplatePool> pool = choosePool(server, regionKey, target.dimension().location());
        if (pool == null) {
            SenDims.LOGGER.warn("Stargate auto-generation: no template pool for {}", target.dimension().location());
            return;
        }
        BlockPos gate = StargatePlacer.place(target, pool);
        if (gate == null || !network.hasStargatesInRegion(regionKey)) {
            SenDims.LOGGER.warn("Stargate auto-generation: built {} in {} but no Stargate was registered", pool.unwrapKey().map(ResourceKey::location).orElse(null), target.dimension().location());
            return;
        }
        SenDims.LOGGER.info("Stargate auto-generation: solar system {} has a new Stargate in {} at {}", regionKey.location(), target.dimension().location(), gate.toShortString());
    }

    private static boolean isExcluded(ResourceLocation dimension) {
        if (dimension.getPath().endsWith("_orbit")) {
            return true;
        }
        String id = dimension.toString();
        for (String excluded : SenDimsConfig.STARGATE_AUTOGEN_EXCLUDED.get()) {
            if (id.equals(excluded)) {
                return true;
            }
        }
        return false;
    }

    private static Holder<StructureTemplatePool> choosePool(MinecraftServer server, ResourceKey<AddressRegion> regionKey, ResourceLocation dimension) {
        Registry<StructureTemplatePool> pools = server.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        ResourceLocation prefix = ResourceLocation.tryParse(SenDimsConfig.STARGATE_AUTOGEN_THEME_POOLS.get());
        if (prefix != null) {
            ResourceLocation themed = new ResourceLocation(prefix.getNamespace(), prefix.getPath() + dimension.getNamespace() + "/" + dimension.getPath());
            Holder<StructureTemplatePool> holder = pools.getHolder(ResourceKey.create(Registries.TEMPLATE_POOL, themed)).orElse(null);
            if (holder != null) {
                return holder;
            }
        }
        ResourceLocation fallback = isPegasusOnly(server, regionKey) ? PEGASUS_POOL : MILKY_WAY_POOL;
        return pools.getHolder(ResourceKey.create(Registries.TEMPLATE_POOL, fallback)).orElse(null);
    }

    private static boolean isPegasusOnly(MinecraftServer server, ResourceKey<AddressRegion> regionKey) {
        Map<ResourceKey<Galaxy>, ?> galaxies = Universe.get(server).getGalaxiesFromAddressRegionKey(regionKey);
        if (galaxies == null) {
            return false;
        }
        boolean pegasus = false;
        for (ResourceKey<Galaxy> galaxy : galaxies.keySet()) {
            if (galaxy.location().equals(MILKY_WAY)) {
                return false;
            }
            pegasus |= galaxy.location().equals(PEGASUS);
        }
        return pegasus;
    }
}
