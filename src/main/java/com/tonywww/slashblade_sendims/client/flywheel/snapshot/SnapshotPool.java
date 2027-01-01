package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;

import java.util.HashMap;
import java.util.Map;

/** Do not churn unique GPU models. Flywheel owns the instancers until renderer reload. */
final class SnapshotPool {
    private static final RendererReloadCache<Boolean, SnapshotPool> POOL = new RendererReloadCache<>(key -> new SnapshotPool());
    record Shared(SnapshotMesh key, Model model) {}
    private final Map<SnapshotMesh, Shared> models = new HashMap<>();
    private int vertices;

    static SnapshotPool current() { return POOL.get(true); }

    // Called on the render thread only.
    Shared intern(SnapshotMesh mesh) {
        var model = models.get(mesh);
        if (model != null) return model;
        if (models.size() >= 512 || vertices + mesh.vertexCount() > 262144) return null;
        model = new Shared(mesh, mesh.bake());
        vertices += mesh.vertexCount();
        models.put(mesh, model);
        return model;
    }
}
