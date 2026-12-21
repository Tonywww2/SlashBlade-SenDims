package com.tonywww.slashblade_sendims.compat.port;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

public final class TriangleTangents {
    private TriangleTangents() {}

    static final String MIXIN = "net/irisshaders/iris/mixin/vertices/MixinBufferBuilder";
    static final String HELPER = "net/irisshaders/iris/vertices/NormalHelper";
    static final String METHOD = "iris$finishPolygon";
    private static VarInsnNode store(MethodNode method, int index) {
        for (var insn : method.instructions)
            if (insn instanceof VarInsnNode var && var.var == index && var.getOpcode() == ISTORE) return var;
        throw new IllegalStateException("Missing local " + index);
    }
    static void patch(MethodNode method) {
        // In this version the triangle loop uses 11 as its index, 13 as its packed
        // normal and 14 as its tangent. The subsequent quad branch reuses these slots.
        var begin = store(method, 11);
        var packed = store(method, 13);
        var result = store(method, 14);
        if (!(packed.getPrevious() instanceof MethodInsnNode read && read.name.equals("getInt"))
                || !(result.getPrevious() instanceof MethodInsnNode calc && calc.owner.equals(HELPER)
                    && calc.name.equals("computeTangentSmooth")))
            throw new IllegalStateException("Unexpected triangle loop");

        // Always miss on the first vertex. NormI8.unpackX/Y/Z only use the low 24 bits.
        int previous = method.maxLocals++;
        var init = new InsnList();
        init.add(new InsnNode(ICONST_M1));
        init.add(new VarInsnNode(ISTORE, previous));
        init.add(new InsnNode(ICONST_0));
        init.add(new VarInsnNode(ISTORE, result.var));
        method.instructions.insert(begin, init);

        // Positions and UVs do not change while finishing this triangle.
        // Reuse local 14 on a hit, leaving all existing buffer writes intact.
        var write = new LabelNode();
        var guard = new InsnList();
        guard.add(new VarInsnNode(ILOAD, packed.var));
        guard.add(new LdcInsnNode(0x00ffffff));
        guard.add(new InsnNode(IAND));
        guard.add(new VarInsnNode(ISTORE, packed.var));
        guard.add(new VarInsnNode(ILOAD, packed.var));
        guard.add(new VarInsnNode(ILOAD, previous));
        guard.add(new JumpInsnNode(IF_ICMPEQ, write));
        guard.add(new VarInsnNode(ILOAD, packed.var));
        guard.add(new VarInsnNode(ISTORE, previous));
        method.instructions.insert(packed, guard);
        method.instructions.insert(result, write);
    }
}
