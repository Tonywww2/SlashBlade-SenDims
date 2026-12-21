package com.tonywww.slashblade_sendims.compat.port;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

public final class ChunkCacheLayout {
    private ChunkCacheLayout() {}

    static final String CACHE = "first/ecopt/EcoptBlockCache";
    static final String TABLE = CACHE+"$Table", ENTRY = CACHE+"$Entry";
    static final String LEVEL = "net/minecraft/world/level/Level";
    static final String CHUNK = "net/minecraft/world/level/chunk/LevelChunk";
    static final String FACTORY = "sdbf$allocateTable";
    static final String NEW_DESC = "(L"+CHUNK+";)L"+TABLE+";";

    static void require(boolean value, String why) {
        if (!value) throw new AssertionError(why);
    }
    static MethodNode method(ClassNode n,String name) {
        return n.methods.stream().filter(m->m.name.equals(name)).findFirst().orElseThrow();
    }
    static InsnList capacity(int local, int constant) {
        InsnList q=new InsnList();
        q.add(new VarInsnNode(ALOAD,local));
        q.add(new FieldInsnNode(GETFIELD,TABLE,"entries","[L"+ENTRY+";"));
        q.add(new InsnNode(ARRAYLENGTH));
        if (constant==1023) {q.add(new InsnNode(ICONST_1));q.add(new InsnNode(ISUB));}
        if (constant==768) {
            q.add(new InsnNode(ICONST_3));q.add(new InsnNode(IMUL));
            q.add(new InsnNode(ICONST_2));q.add(new InsnNode(IUSHR));
        }
        return q;
    }
    static void patchBounds(MethodNode m,int local,int expectedSlots,int expectedMasks,int expectedLimits,int expectedHashes) {
        int slots=0,masks=0,limits=0,hashes=0;
        for (var i:m.instructions.toArray()) {
            if (i instanceof IntInsnNode n && n.getOpcode()==SIPUSH) {
                switch(n.operand) {
                    case 1024 -> slots++;
                    case 1023 -> masks++;
                    case 768 -> limits++;
                    default -> throw new AssertionError("Unexpected bound "+n.operand);
                }
                m.instructions.insertBefore(n,capacity(local,n.operand));m.instructions.remove(n);
            }
            if(i instanceof MethodInsnNode call && call.owner.equals(CACHE) && call.name.equals("slot")) {
                require(call.desc.equals("(J)I"), "hash signature");
                InsnList mask=capacity(local,1023);mask.add(new InsnNode(IAND));
                m.instructions.insert(call,mask);hashes++;
            }
        }
        require(slots==expectedSlots && masks==expectedMasks && limits==expectedLimits && hashes==expectedHashes,
            "Unexpected capacity uses in "+m.name);
        m.maxStack+=3;
    }
    static void patchTable(ClassNode n) {
        patchBounds(method(n,"clear"),0,1,0,0,0);
        // Keep the original 1024-slot constructor. Only the client calls this additional constructor.
        var ctor=new MethodNode(0,"<init>","(Z)V",null,null);
        ctor.visitCode();
        ctor.visitVarInsn(ALOAD,0);ctor.visitMethodInsn(INVOKESPECIAL,"java/lang/Object","<init>","()V",false);
        ctor.visitVarInsn(ALOAD,0);ctor.visitIntInsn(SIPUSH,512);ctor.visitTypeInsn(ANEWARRAY,ENTRY);
        ctor.visitFieldInsn(PUTFIELD,TABLE,"entries","[L"+ENTRY+";");
        ctor.visitInsn(RETURN);ctor.visitMaxs(2,2);ctor.visitEnd();
        n.methods.add(ctor);
    }
    static void patchCache(ClassNode n) {
        var read=method(n,"getBlockState");var fill=method(n,"fill");
        patchBounds(read,2,1,1,0,1);
        patchBounds(fill,4,1,1,1,2);
        int count=0;
        for(var i:read.instructions.toArray()) {
            if (i instanceof TypeInsnNode a && a.getOpcode()==NEW && a.desc.equals(TABLE)) {
                var dup=a.getNext();var call=dup.getNext();
                require(dup.getOpcode()==DUP && call instanceof MethodInsnNode c &&
                    c.owner.equals(TABLE) && c.name.equals("<init>") && c.desc.equals("()V"),"constructor shape");
                read.instructions.set(a,new VarInsnNode(ALOAD,0));read.instructions.remove(dup);
                read.instructions.set(call,new MethodInsnNode(INVOKESTATIC,CACHE,FACTORY,NEW_DESC,false));count++;
            }
        }
        require(count==1,"one allocation site");
        // A missing companion patch must not break the original table in a partial deployment.
        var m=new MethodNode(ACC_PRIVATE|ACC_STATIC,FACTORY,NEW_DESC,null,null);
        Label begin=new Label(), end=new Label(), failed=new Label(), fallback=new Label();
        m.visitCode();m.visitTryCatchBlock(begin,end,failed,"java/lang/NoSuchMethodError");
        m.visitLabel(begin);
        m.visitVarInsn(ALOAD,0);m.visitMethodInsn(INVOKEVIRTUAL,CHUNK,"m_62953_","()L"+LEVEL+";",false);
        m.visitVarInsn(ASTORE,1);
        m.visitVarInsn(ALOAD,1);m.visitJumpInsn(IFNULL,fallback);
        m.visitVarInsn(ALOAD,1);m.visitFieldInsn(GETFIELD,LEVEL,"f_46443_","Z");m.visitJumpInsn(IFEQ,fallback);
        m.visitTypeInsn(NEW,TABLE);m.visitInsn(DUP);m.visitInsn(ICONST_1);
        m.visitMethodInsn(INVOKESPECIAL,TABLE,"<init>","(Z)V",false);m.visitLabel(end);m.visitInsn(ARETURN);
        m.visitLabel(failed);m.visitFrame(F_SAME1,0,null,1,new Object[]{"java/lang/NoSuchMethodError"});
        m.visitInsn(POP);
        m.visitLabel(fallback);m.visitFrame(F_SAME,0,null,0,null);
        m.visitTypeInsn(NEW,TABLE);m.visitInsn(DUP);m.visitMethodInsn(INVOKESPECIAL,TABLE,"<init>","()V",false);
        m.visitInsn(ARETURN);m.visitMaxs(3,2);m.visitEnd();
        n.methods.add(m);
    }
}
