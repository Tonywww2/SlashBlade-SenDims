package com.tonywww.slashblade_sendims.utils;

import se.mickelus.tetra.module.data.MaterialData;
import se.mickelus.tetra.module.schematic.OutcomeMaterial;

public interface IMaterialData {
    static IMaterialData cast(MaterialData data) {
        return (IMaterialData) data;
    }

    // Tetra has already rounded the schematic cost and applied its offset.
    // Only positive inputs require a minimum. Keep deliberately free outcomes unchanged.
    static OutcomeMaterial applyCountFactor(MaterialData data, OutcomeMaterial material) {
        float factor = cast(data).slashBlade_SenDims$getCountFactor();
        if (factor == 1F || material.count <= 0) return material;

        int count = Math.max(1, (int) (material.count * factor));
        if (count == material.count) return material;
        // offsetCount also updates the cached display stacks without changing the shared ingredient.
        return material.offsetCount(1F, count - material.count);
    }

    float slashBlade_SenDims$getCountFactor();
    void slashBlade_SenDims$setCountFactor(float factor);
}
