package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import codechicken.lib.render.CCModel;
import codechicken.lib.render.model.OBJParser;
import codechicken.lib.vec.Scale;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.material.WriteMask;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.FogShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.resources.ResourceLocation;

/** Draconic Evolution's OBJ models, prepared the way its renderers prepare them. */
enum DraconicModels {
    STABILIZER,
    STABILIZER_ACTIVE,
    PYLON,
    PYLON_SHELL,
    INNER_CORE;

    private static final RendererReloadCache<DraconicModels, Model> CACHE = new RendererReloadCache<>(DraconicModels::load);

    Model get() {
        return CACHE.get(this);
    }

    private Model load() {
        return switch (this) {
            case STABILIZER -> record(stabilizer()).model(material("block/energy_core/stabilizer_large").build());
            // The running stabilizer uses a shader without diffuse shading or fog.
            case STABILIZER_ACTIVE -> record(stabilizer()).model(material("block/energy_core/stabilizer_large")
                    .diffuse(false).fog(FogShaders.NONE).cutout(CutoutShaders.ONE_TENTH).build());
            case PYLON -> record(pylon()).model(material("block/pylon_sphere_texture").build());
            case PYLON_SHELL -> record(pylon()).model(material("block/pylon_sphere_texture")
                    .diffuse(false).useLight(false).fog(FogShaders.NONE)
                    .transparency(Transparency.LIGHTNING).writeMask(WriteMask.COLOR).build());
            case INNER_CORE -> record(parse("block/energy_core/energy_core_model").computeNormals())
                    .model(material("block/energy_core/energy_core_base").build());
        };
    }

    private static CCModel stabilizer() {
        return parse("block/energy_core/stabilizer_large").backfacedCopy();
    }

    private static CCModel pylon() {
        return parse("pylon_sphere").apply(new Scale(-0.35, -0.35, -0.35)).computeNormals();
    }

    private static CCModel parse(String name) {
        return CCModel.combine(new OBJParser(id("models/" + name + ".obj")).quads().ignoreMtl().parse().values());
    }

    private static SimpleMaterial.Builder material(String texture) {
        return SimpleMaterial.builder().texture(id("textures/" + texture + ".png")).mipmap(false);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("draconicevolution", path);
    }

    private static QuadRecorder record(CCModel model) {
        var out = new QuadRecorder();
        var normals = model.normals();
        for (int i = 0; i < model.verts.length; i++) {
            var vertex = model.verts[i];
            var normal = normals[i];
            out.vertex(vertex.vec.x, vertex.vec.y, vertex.vec.z).uv((float) vertex.uv.u, (float) vertex.uv.v)
                    .normal((float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        }
        return out;
    }
}
