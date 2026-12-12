package com.tonywww.slashblade_sendims.jade;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.utils.MiningLevels;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade 里看方块时多一行「挖掘等级：钻石（5）」，只对需要正确工具的方块显示。可在 Jade 设置里关闭。 */
@WailaPlugin
public class MiningLevelJadePlugin implements IWailaPlugin {
    public static final ResourceLocation UID = new ResourceLocation(SenDims.MOD_ID, "mining_level");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, Block.class);
    }

    public enum Provider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            Component line = MiningLevels.describe(accessor.getBlockState());
            if (line != null) tooltip.add(line);
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
