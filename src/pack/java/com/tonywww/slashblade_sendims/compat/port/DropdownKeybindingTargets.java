package com.tonywww.slashblade_sendims.compat.port;

import com.bawnorton.mixinsquared.adjuster.tools.AdjustableAnnotationNode;
import com.bawnorton.mixinsquared.adjuster.tools.type.MethodListAnnotationNode;
import com.bawnorton.mixinsquared.api.MixinAnnotationAdjuster;
import java.util.List;
import net.minecraftforge.fml.loading.FMLLoader;
import org.objectweb.asm.tree.MethodNode;

/**
 * Drop-Down Keybindings 1.0.0 disables remapping for Controlling's category row.
 * Its two inherited Minecraft methods still use SRG names on Forge 1.20.1.
 */
public final class DropdownKeybindingTargets implements MixinAnnotationAdjuster {
    private static final String CATEGORY_MIXIN =
            "org.mesdage.dropdown_keybindings.mixin.integration.controlling.NewKeyBindsListMixin$CategoryEntryMixin";

    @Override
    public AdjustableAnnotationNode adjust(List<String> targets, String mixin, MethodNode handler,
                                           AdjustableAnnotationNode annotation) {
        if (!CATEGORY_MIXIN.equals(mixin) || !(annotation instanceof MethodListAnnotationNode injector)
                || !FMLLoader.isProduction()) {
            return annotation;
        }

        if (handler.name.equals("renderButton") && injector.getMethod().equals(List.of("render"))) {
            injector.setMethod(List.of("m_6311_(Lnet/minecraft/client/gui/GuiGraphics;IIIIIIIZF)V"));
        } else if (handler.name.equals("addButton") && injector.getMethod().equals(List.of("children"))) {
            injector.setMethod(List.of("m_6702_()Ljava/util/List;"));
        }
        return annotation;
    }
}
