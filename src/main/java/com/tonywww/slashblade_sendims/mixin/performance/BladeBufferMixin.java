package com.tonywww.slashblade_sendims.mixin.performance;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultedVertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.client.performance.ObjGroupBatch;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BufferBuilder.class)
public abstract class BladeBufferMixin extends DefaultedVertexConsumer implements ObjGroupBatch.Sink {
    @Shadow private ByteBuffer buffer;
    @Shadow private int nextElementByte;
    @Shadow private int vertices;
    @Shadow private int elementIndex;
    @Shadow private VertexFormat format;
    @Shadow private VertexFormat.Mode mode;
    @Shadow private boolean building;

    @Override public ByteBuffer sdbf$buffer() { return buffer; }
    @Override public int sdbf$offset() { return nextElementByte; }
    @Override public VertexFormat sdbf$triangleFormat() {
        return building && mode == VertexFormat.Mode.TRIANGLES && vertices % 3 == 0
                && elementIndex == 0 && !defaultColorSet ? format : null;
    }
}
