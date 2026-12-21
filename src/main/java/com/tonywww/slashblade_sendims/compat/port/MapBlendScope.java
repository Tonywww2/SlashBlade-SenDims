package com.tonywww.slashblade_sendims.compat.port;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

public final class MapBlendScope {
    private MapBlendScope() {}

    static final String WRITER = "xaero/common/minimap/write/MinimapWriter";
    static final String CALC = "xaero/common/minimap/write/biome/BiomeBlendCalculator";
    static final String LEVEL = "net/minecraft/world/level/Level";
    static final String PREPARE = "(L"+LEVEL+";Z)V";
    static final String WRITE = "(Lxaero/common/minimap/MinimapProcessor;DDDL"+LEVEL+";IZ)Z";
    static void require(boolean value, String why) {
        if (!value) throw new AssertionError(why);
    }
    static MethodNode method(ClassNode n,String name) {
        return n.methods.stream().filter(m->m.name.equals(name)).findFirst().orElseThrow();
    }
    static InsnList prepare(boolean active) {
        InsnList out = new InsnList();
        out.add(new VarInsnNode(ALOAD,0));
        out.add(new FieldInsnNode(GETFIELD, WRITER, "biomeBlendCalculator", "L"+CALC+";"));
        if (active) {
            out.add(new VarInsnNode(ALOAD,8));
            out.add(new VarInsnNode(ALOAD,0));
            out.add(new FieldInsnNode(GETFIELD, WRITER, "loadingBiomeBlending", "Z"));
        } else {
            out.add(new InsnNode(ACONST_NULL));
            out.add(new InsnNode(ICONST_0));
        }
        out.add(new MethodInsnNode(INVOKEVIRTUAL,CALC,"prepare",PREPARE,false));
        return out;
    }
    static void scope(MethodNode m) {
        require(m.name.equals("writeChunk") && m.desc.equals(WRITE) && (m.access & ACC_STATIC)==0,"writeChunk");
        AbstractInsnNode exit=null;
        for (var insn : m.instructions.toArray()) if (insn.getOpcode()==IRETURN) {
            require(exit==null,"extra return"); exit=insn;
        }
        require(exit!=null,"missing return");
        // On partial tiles the original writer jumps past its initial prepare.
        // Restore the current world even there. Keep the original call so option
        // changes at the start of a full rescan still take effect immediately.
        var start=new LabelNode(); var end=new LabelNode(); var onFailure=new LabelNode();
        var prologue=prepare(true); prologue.add(start); m.instructions.insert(prologue);
        var finish=prepare(false); finish.insert(end); m.instructions.insertBefore(exit,finish);
        // The original monitor handlers have priority. Preserve the boolean or
        // exception on the operand stack across the field reset.
        m.tryCatchBlocks.add(new TryCatchBlockNode(start,end,onFailure,null));
        m.instructions.add(onFailure);
        m.instructions.add(new FrameNode(F_FULL,1,new Object[]{WRITER},1,new Object[]{"java/lang/Throwable"}));
        m.instructions.add(prepare(false));
        m.instructions.add(new InsnNode(ATHROW));
        m.maxStack=Math.max(4,m.maxStack);
    }
}
