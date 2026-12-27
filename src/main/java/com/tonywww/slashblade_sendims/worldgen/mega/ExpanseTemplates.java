package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.JigsawBlock;

import java.util.Map;
import java.util.WeakHashMap;

/** Only the compiled column palette survives a placement. Vanilla's unbounded template
 * repository must not retain millions of individual BlockPos/StructureBlockInfo objects. */
final class ExpanseTemplates {
    private static final Map<ResourceManager, Cache<ResourceLocation, MegaBlocks>> CACHES = new WeakHashMap<>();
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
        return get(level, new ResourceLocation("sdbf", "mega/" + room.site() + "/" + room.kind()));
    }

    static MegaBlocks get(ServerLevel level, ResourceLocation id) {
        Cache<ResourceLocation, MegaBlocks> cache;
        var pack = level.getServer().getResourceManager();
        synchronized (CACHES) {
            cache = CACHES.computeIfAbsent(pack, ignored -> CacheBuilder.newBuilder().maximumSize(160).build());
        }
        return cache.asMap().computeIfAbsent(id, key -> {
            var templates = level.getStructureManager();
            var source = templates.get(key).orElseThrow(() -> new IllegalStateException("Missing district: " + key));
            var cooked = MegaBlocks.of(source);
            // These keys belong exclusively to the satellite Jigsaw pools.
            templates.remove(key);
            var sockets = cooked.jigsaws();
            boolean bridge = cooked.depth == 7;
            if (bridge && (cooked.width != 2 * HALF_SPAN + 1 || cooked.height < BELOW + ABOVE + 1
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
