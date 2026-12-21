package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import dev.latvian.mods.kubejs.recipe.schema.RecipeNamespace;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;

@Pseudo
@Mixin(targets = {"dev.latvian.mods.kubejs.thermal.KubeJSThermalPlugin"}, remap = false, priority = 1000)
public abstract class KubeJSThermalPluginMixin {
    @Redirect(method = "registerRecipeSchemas", at = @At(value = "INVOKE",
            target = "Ldev/latvian/mods/kubejs/recipe/schema/RecipeNamespace;register(Ljava/lang/String;Ldev/latvian/mods/kubejs/recipe/schema/RecipeSchema;)Ldev/latvian/mods/kubejs/recipe/schema/RecipeNamespace;"))
    private RecipeNamespace sdbf$skipTreeMapping(RecipeNamespace root, String id, RecipeSchema schema) {
        return "tree_extractor".equals(id) ? root : root.register(id, schema);
    }
}
