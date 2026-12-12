package com.tonywww.slashblade_sendims.mixin.lsp;

import com.tonywww.slashblade_sendims.compat.lsp.GroundPound;
import mods.flammpfeil.slashblade.registry.combo.ComboState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Supplier;

/**
 * 坠地米字斩：替换 LSP 起手（ground_pound_start）和落地（ground_pound_impact）两段连招的注册，
 * 新的两段见 GroundPound。收招段和 SA 本身不变。
 */
@Pseudo
@Mixin(targets = "net.royling.lsp.SlashArt.ModComboStates", remap = false)
public abstract class LspGroundPoundMixin {
    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/registries/DeferredRegister;register(Ljava/lang/String;Ljava/util/function/Supplier;)Lnet/minecraftforge/registries/RegistryObject;"),
            remap = false
    )
    private static RegistryObject<ComboState> sendims$groundPound(
            DeferredRegister<ComboState> register,
            String name,
            Supplier<ComboState> supplier) {
        return switch (name) {
            case "ground_pound_start" -> register.register(name, GroundPound::start);
            case "ground_pound_impact" -> register.register(name, GroundPound::dive);
            default -> register.register(name, supplier);
        };
    }
}
