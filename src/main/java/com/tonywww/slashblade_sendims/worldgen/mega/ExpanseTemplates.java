package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;

import java.util.Map;
import java.util.WeakHashMap;

/** Only the compiled column palette survives a placement. Vanilla's unbounded template
 * repository must not retain millions of individual BlockPos/StructureBlockInfo objects. */
final class ExpanseTemplates {
    private record Shape(ResourceLocation key, int zone, int sides) {}
    private static final Rotation[] TURNS = Rotation.values();
    private static final Map<ResourceManager, Cache<Shape, MegaBlocks>> CACHES = new WeakHashMap<>();
    private ExpanseTemplates() {}

    // Seven rows between 41-block rooms on 48-block centres. Their cross-section
    // includes the exterior beams and eaves. Match docs/tools/megastructures/expanse.py.
    private static final int HALF_SPAN = 14, BELOW = 3, ABOVE = 13;
    static final BlockPos LINK_PIVOT = new BlockPos(HALF_SPAN, BELOW, 3);
    private static final BlockPos[] LINK_CORNERS = new BlockPos[7];

    static {
        for (int rise = 0; rise < LINK_CORNERS.length; rise++)
            LINK_CORNERS[rise] = new BlockPos(2 * HALF_SPAN, BELOW + ABOVE + rise, 6);
    }

    static BlockPos linkCorner(int rise) {
        return LINK_CORNERS[rise];
    }

    static MegaBlocks get(ServerLevel level, MegaRoom room) {
        var id = new ResourceLocation("sdbf", "mega/" + room.site() + "/" + room.kind());
        Cache<Shape,MegaBlocks> cache;
        var pack = level.getServer().getResourceManager();
        synchronized (CACHES) {
            cache = CACHES.computeIfAbsent(pack, ignored -> CacheBuilder.newBuilder().maximumSize(176).build());
        }
        if (room.union() == 0) return read(level, cache, id, false);
        int local = MegaBlocks.localMask(room.union(), TURNS[room.facing().get2DDataValue()]);
        var key = new Shape(id, room.zone(), local);
        MegaBlocks result = cache.getIfPresent(key);
        if (result != null) return result;
        // Resolve the two source keys outside the map update. Never nest cache loaders.
        var original = read(level, cache, id, false);
        var wing = read(level, cache, ExpanseHalls.wing(room.site(), room.zone()), true);
        return cache.asMap().computeIfAbsent(key, ignored -> ExpanseHalls.merge(original, wing, local));
    }

    private static MegaBlocks read(ServerLevel level, Cache<Shape,MegaBlocks> cache,
                                   ResourceLocation key, boolean wing) {
        return cache.asMap().computeIfAbsent(new Shape(key, 0, 0), ignored -> {
            var templates = level.getStructureManager();
            var source = templates.get(key).orElseThrow(() -> new IllegalStateException("Missing district: " + key));
            var cooked = MegaBlocks.of(source);
            // These keys belong exclusively to the satellite Jigsaw pools.
            templates.remove(key);
            var sockets = cooked.jigsaws();
            if (wing) {
                if (!sockets.isEmpty() || cooked.width != 31 || cooked.depth != 21 || cooked.height != 24)
                    throw new IllegalStateException("Invalid building wing: " + key);
                return cooked;
            }
            boolean bridge = cooked.depth == 7;
            boolean bay = key.getPath().contains("/district/bay_");
            if (bay ? !bridge || cooked.width != 31 || cooked.height != 24
                    : bridge && (cooked.width != 2 * HALF_SPAN + 1 || cooked.height < BELOW + ABOVE + 1
                    || cooked.height > BELOW + ABOVE + LINK_CORNERS.length))
                throw new IllegalStateException("Invalid district link dimensions: " + key);
            if (sockets.size() != (bridge ? 2 : 4)) throw new IllegalStateException("Unpaired sockets: " + key);
            int faces = 0;
            String prefix = key.getNamespace() + ":" + key.getPath().substring(0, key.getPath().lastIndexOf('/') + 1);
            for (var joint : sockets) {
                var face = JigsawBlock.getFrontFacing(joint.state());
                var tag = joint.nbt();
                var center = new BlockPos(cooked.width / 2, joint.pos().getY(), cooked.depth / 2);
                if (tag == null || !face.getAxis().isHorizontal()
                        || !center.relative(face, bridge ? 3 : 20).equals(joint.pos())
                        || !tag.getString("name").equals(prefix + (bridge ? "link" : "room"))
                        || !tag.getString("target").equals(prefix + (bridge ? "room" : "link")))
                    throw new IllegalStateException("Bad Jigsaw joint in " + key);
                faces |= 1 << face.get2DDataValue();
            }
            if (faces != (bridge ? 5 : 15)) throw new IllegalStateException("Invalid district orientation: " + key);
            return cooked;
        });
    }

    static int[] points(MegaBlocks blocks, String key) {
        for (var socket : blocks.jigsaws())
            if (socket.nbt() != null && socket.nbt().contains(key)) return socket.nbt().getIntArray(key);
        return new int[0];
    }
}
