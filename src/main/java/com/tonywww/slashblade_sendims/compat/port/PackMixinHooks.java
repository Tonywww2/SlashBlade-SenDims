package com.tonywww.slashblade_sendims.compat.port;

import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

public final class PackMixinHooks {
    private PackMixinHooks() {}

    private static final String PREFIX = "com.tonywww.slashblade_sendims.mixin.port.";
    private static final String HOLDER = "com/yungnickyoung/minecraft/yungscavebiomes/world/NoiseSamplerBiomeHolder";
    private static boolean dedicated() {
        return net.minecraftforge.fml.loading.FMLLoader.getDist().isDedicatedServer();
    }

    public static boolean enabled(String name, ClassLoader loader) {
        if (!name.startsWith(PREFIX)) return true;
        if ("SbtDedicatedIngredientMixin".equals(simple(name))
                && (!dedicated() || loader.getResource("com/bawnorton/mixinsquared/api/MixinCanceller.class") == null)) return false;
        if ("SbtRegistryMixin".equals(simple(name)) && dedicated()) return false;
        if ("RecipeTransferManagerMixin".equals(simple(name)) && !hasLegacyJeiTransferCache(loader)) return false;
        String dependency = switch (simple(name)) {
            case "CinematicRendererMixin" -> "net/unusual/block_factorys_bosses/mixins/client/CinematicEntitiesMixin";
            case "ChunkAutoSaveMixin" -> "com/ishland/c2me/opts/scheduling/common/idle_tasks/IThreadedAnvilChunkStorage";
            case "NoiseChunkLevelMixin", "FrostAquiferMixin" -> HOLDER;
            case "SbtRegistryMixin", "SbtDedicatedIngredientMixin" -> "net/yiran/sbtetra/core/mixins/slashblade/SlashBladeIngredientMixin";
            case "CollapsedControlsMixin" -> "org/mesdage/dropdown_keybindings/integration/controlling/INewCategoryEntry";
            case "BufferPolygonsMixin" -> "net/irisshaders/iris/vertices/ExtendedVertexLayout";
            default -> null;
        };
        if ("CinematicRendererMixin".equals(simple(name)) &&
                loader.getResource("com/ccr4ft3r/lightspeed/client/renderer/LazyBlockEntityRenderer.class") == null) return false;
        return dependency == null || loader.getResource(dependency + ".class") != null;
    }

    // JEI 15.75 removed the unsupported-menu cache; only patch versions that still own it.
    private static boolean hasLegacyJeiTransferCache(ClassLoader loader) {
        String path = "mezz/jei/library/recipes/RecipeTransferManager.class";
        try (var input = loader.getResourceAsStream(path)) {
            if (input == null) return false;
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            for (FieldNode field : node.fields) {
                if (field.name.equals("unsupportedContainers") && field.desc.equals("Ljava/util/Set;")
                        && (field.access & (ACC_STATIC | ACC_FINAL)) == ACC_FINAL) return true;
            }
            return false;
        } catch (java.io.IOException | RuntimeException e) {
            return false;
        }
    }

    private static String simple(String name) { return name.substring(name.lastIndexOf('.') + 1); }

    public static void before(String name, ClassNode target) {
        if (!name.startsWith(PREFIX)) return;
        switch (simple(name)) {
            case "BonsaiPotBlockMixin" -> {
                if (Thread.currentThread().getContextClassLoader().getResource("mcjty/theoneprobe/api/IProbeInfo.class") == null)
                    target.methods.removeIf(m -> m.name.equals("addProbeInfo") && m.desc.contains("Lmcjty/theoneprobe/api/ProbeMode;"));
            }
            case "MultiblockSchematicBlockMixin" -> {
                if (dedicated()) target.methods.removeIf(m -> (m.name.startsWith("spawnParticle") || m.name.startsWith("lambda$spawnParticles$"))
                        && m.desc.contains("Lnet/minecraft/client/multiplayer/ClientLevel;"));
            }
            case "Issue10684Mixin" -> guardForeignJar(target);
            case "EcoptBlockCacheMixin" -> ChunkCacheLayout.patchCache(target);
            case "EcoptBlockCacheTableMixin" -> ChunkCacheLayout.patchTable(target);
            case "MinimapWriterMixin" -> MapBlendScope.scope(MapBlendScope.method(target, "writeChunk"));
        }
    }

    public static void after(String name, ClassNode target) {
        if (!name.startsWith(PREFIX)) return;
        for (MethodNode method : target.methods) {
            switch (simple(name)) {
                case "ChunkAutoSaveMixin" -> {
                    if (method.name.equals("runOneChunkAutoSave") && method.desc.equals("()Z")) replaceSaveLoop(target, method);
                }
                case "BufferPolygonsMixin" -> {
                    if (method.name.endsWith("iris$finishPolygon") && method.desc.equals("(Ljava/nio/ByteBuffer;ILnet/irisshaders/iris/vertices/ExtendedVertexLayout;I)V"))
                        TriangleTangents.patch(method);
                }
                case "CinematicRendererMixin" -> {
                    if (method.name.equals("setCameraBone")) unwrapRenderer(method);
                }
                case "SbtRegistryMixin" -> {
                    if (method.name.endsWith("sbt$createSbtCandidate")) commonRegistry(method);
                }
                case "FrostAquiferMixin" -> {
                    if (method.name.contains("yungscavebiomes_noLavaAquifersInFrostedCaves")) guardAquifer(method);
                }
            }
        }
    }

    // SecureJar belongs to the launcher module. Declaring it on a redirect would make
    // Mixin resolve class metadata through the game loader, where it is not visible.
    private static void guardForeignJar(ClassNode target) {
        for (MethodNode method : target.methods) {
            if (!method.name.equals("lambda$closeDanglingJars$3")) continue;
            for (var insn : method.instructions.toArray()) {
                if (!(insn instanceof MethodInsnNode call) || !call.owner.equals("java/lang/invoke/VarHandle")
                        || !call.desc.startsWith("(Lcpw/mods/jarhandling/SecureJar;")) continue;
                LabelNode valid = new LabelNode();
                InsnList test = new InsnList();
                test.add(new InsnNode(DUP));
                test.add(new TypeInsnNode(INSTANCEOF, "cpw/mods/jarhandling/impl/Jar"));
                test.add(new JumpInsnNode(IFNE, valid));
                test.add(new InsnNode(POP2));
                test.add(new InsnNode(ACONST_NULL));
                test.add(new InsnNode(ARETURN));
                test.add(valid);
                method.instructions.insertBefore(call, test);
                method.maxStack++;
                return;
            }
        }
        throw new IllegalStateException("AllTheLeaks jar lookup changed");
    }

    private static void replaceSaveLoop(ClassNode target, MethodNode method) {
        var queue = target.fields.stream().filter(f -> f.name.endsWith("dirtyChunkPosForAutoSave")).findFirst().orElseThrow();
        var save = target.methods.stream().filter(m -> m.name.endsWith("sdbf$saveOne")).findFirst().orElseThrow();
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        method.visitVarInsn(ALOAD, 0);
        method.visitVarInsn(ALOAD, 0);
        method.visitFieldInsn(GETFIELD, target.name, queue.name, queue.desc);
        method.visitMethodInsn(INVOKESPECIAL, target.name, save.name, save.desc, false);
        method.visitInsn(IRETURN);
        method.visitMaxs(2, 1);
    }

    private static void guardAquifer(MethodNode method) {
        for (var insn : method.instructions.toArray()) {
            if (!(insn instanceof TypeInsnNode cast) || !cast.desc.equals(HOLDER)) continue;
            LabelNode overworld = new LabelNode();
            InsnList code = new InsnList();
            code.add(new InsnNode(DUP));
            code.add(new MethodInsnNode(INVOKEINTERFACE, HOLDER, "getLevel", "()Lnet/minecraft/resources/ResourceKey;", true));
            code.add(new FieldInsnNode(GETSTATIC, "net/minecraft/world/level/Level", "f_46428_", "Lnet/minecraft/resources/ResourceKey;"));
            code.add(new JumpInsnNode(IF_ACMPEQ, overworld));
            code.add(new InsnNode(POP));
            code.add(new InsnNode(RETURN));
            code.add(overworld);
            method.instructions.insert(cast, code);
            return;
        }
    }

    private static void unwrapRenderer(MethodNode method) {
        String renderer = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;";
        for (var insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode call && call.name.equals("m_112265_") && call.desc.endsWith(renderer))
                method.instructions.insert(insn, new MethodInsnNode(INVOKESTATIC,
                        "com/ccr4ft3r/lightspeed/client/renderer/LazyBlockEntityRenderer", "unwrap", "(" + renderer + ")" + renderer, false));
        }
    }

    private static void commonRegistry(MethodNode method) {
        var code = method.instructions;
        for (var insn : code.toArray()) {
            if (!(insn instanceof MethodInsnNode mc) || !mc.owner.equals("net/minecraft/client/Minecraft")
                    || !mc.name.equals("m_91087_")) continue;
            var connection = mc.getNext();
            if (!(connection instanceof MethodInsnNode get) || !get.name.equals("m_91403_")) continue;
            if (connection.getNext() instanceof MethodInsnNode read && read.name.equals("m_105152_")) code.remove(read);
            code.remove(connection);
            code.set(mc, new MethodInsnNode(INVOKESTATIC, "com/tonywww/slashblade_sendims/compat/SlashBladeTetraRegistries",
                    "clientRegistries", "()Lnet/minecraft/core/RegistryAccess;", false));
        }
    }
}
