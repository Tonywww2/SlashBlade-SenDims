package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.mixin.flywheelsnapshot.CompositeAccess;
import com.tonywww.slashblade_sendims.mixin.flywheelsnapshot.StateAccess;
import com.tonywww.slashblade_sendims.mixin.flywheelsnapshot.TextureAccess;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** Require the exact built-in pipeline, not merely the same texture or vertex format. */
final class SnapshotMaterials {
    private SnapshotMaterials() {}

    static Material lookup(RenderType layer) {
        if (layer.mode() != VertexFormat.Mode.QUADS) return null;
        var block = ModelUtil.getMaterial(layer, true);
        if (block != null) return block;
        var item = ModelUtil.getItemMaterial(layer);
        if (item != null && item != Materials.GLINT && item != Materials.GLINT_ENTITY) return item;
        if (!(layer instanceof CompositeAccess composite)
                || !((Object) composite.sdbf$state() instanceof StateAccess state)
                || !(state.sdbf$textureState() instanceof TextureAccess texture)) return null;
        var id = texture.sdbf$texture().orElse(null);
        if (id == null) return null;
        var builder = SimpleMaterial.builder().texture(id).mipmap(TextureAtlas.LOCATION_BLOCKS.equals(id));
        if (layer == RenderType.entitySolid(id)) return builder.build();
        builder.cutout(CutoutShaders.ONE_TENTH);
        if (layer == RenderType.entityCutout(id)) return builder.build();
        if (layer == RenderType.entityCutoutNoCull(id) || layer == RenderType.entityCutoutNoCull(id, false))
            return builder.backfaceCulling(false).build();
        builder.transparency(Transparency.TRANSLUCENT);
        if (layer == RenderType.entityTranslucentCull(id) || layer == RenderType.itemEntityTranslucentCull(id))
            return builder.build();
        if (layer == RenderType.entityTranslucent(id) || layer == RenderType.entityTranslucent(id, false))
            return builder.backfaceCulling(false).build();
        return null;
    }
}
