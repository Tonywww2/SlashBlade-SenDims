package com.tonywww.slashblade_sendims.debug;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 地物顺序检查（临时，查完第一层深境的生成崩溃后删除）。服务端启动完成、玩家进入之前，对维度 ID 含 deep_realm 的维度，
 * 两两比较其中生物群系的最终地物列表（包含各种生物群系修改器追加的地物），找出在两个群系里前后顺序相反的地物，
 * 按「[SDBF feature-order]」记进日志。原版的「Feature order cycle」只报群系不报地物，这里补上具体是哪几个地物。只读。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class FeatureOrderDebugger {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG = "[SDBF feature-order] ";
    private static final int MAX_REPORTS = 30;

    private record Node(PlacedFeature feature, int step) {
    }

    private FeatureOrderDebugger() {
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        Registry<PlacedFeature> features = event.getServer().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        Registry<Biome> biomes = event.getServer().registryAccess().registryOrThrow(Registries.BIOME);
        for (ServerLevel level : event.getServer().getAllLevels()) {
            ResourceLocation dimension = level.dimension().location();
            if (!dimension.getPath().contains("deep_realm")) continue;
            try {
                check(dimension, new ArrayList<>(level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()), features, biomes);
            } catch (Throwable error) {
                LOGGER.warn(TAG + "check failed for {}", dimension, error);
            }
        }
    }

    private static void check(ResourceLocation dimension, List<Holder<Biome>> holders, Registry<PlacedFeature> features, Registry<Biome> biomes) {
        List<String> names = new ArrayList<>();
        List<Map<Node, Integer>> orders = new ArrayList<>();
        for (Holder<Biome> holder : holders) {
            names.add(holder.unwrapKey().map(key -> key.location().toString()).orElse(String.valueOf(biomes.getKey(holder.value()))));
            Map<Node, Integer> order = new HashMap<>();
            List<HolderSet<PlacedFeature>> steps = holder.value().getGenerationSettings().features();
            int index = 0;
            for (int step = 0; step < steps.size(); step++) {
                for (Holder<PlacedFeature> feature : steps.get(step)) {
                    Node node = new Node(feature.value(), step);
                    if (order.containsKey(node)) {
                        LOGGER.info(TAG + "{} {}: {} appears twice in step {}", dimension, names.get(names.size() - 1),
                                features.getKey(feature.value()), step);
                    } else {
                        order.put(node, index);
                    }
                    index++;
                }
            }
            orders.add(order);
        }
        int reports = 0;
        for (int a = 0; a < orders.size(); a++) {
            for (int b = a + 1; b < orders.size(); b++) {
                Map<Node, Integer> first = orders.get(a);
                Map<Node, Integer> second = orders.get(b);
                List<Node> common = new ArrayList<>();
                for (Node node : first.keySet()) {
                    if (second.containsKey(node)) common.add(node);
                }
                common.sort((x, y) -> Integer.compare(first.get(x), first.get(y)));
                for (int i = 0; i < common.size(); i++) {
                    for (int j = i + 1; j < common.size(); j++) {
                        Node x = common.get(i);
                        Node y = common.get(j);
                        if (second.get(x) < second.get(y)) continue;
                        if (reports++ >= MAX_REPORTS) {
                            LOGGER.info(TAG + "{}: more conflicts omitted", dimension);
                            return;
                        }
                        LOGGER.info(TAG + "{}: {} has {} (step {}) before {} (step {}), {} has them the other way", dimension,
                                names.get(a), features.getKey(x.feature()), x.step(), features.getKey(y.feature()), y.step(), names.get(b));
                    }
                }
            }
        }
        LOGGER.info(TAG + "{}: checked {} biomes, {} conflicts", dimension, orders.size(), reports);
    }
}
