package com.tonywww.slashblade_sendims.mixin.port.client;

import com.blamejared.controlling.client.NewKeyBindsList;
import com.blamejared.controlling.mixin.AccessKeyBindsScreen;
import java.util.List;
import org.mesdage.dropdown_keybindings.integration.controlling.INewCategoryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Collapse only the visible rows. Controlling keeps the full list for filtering and rebinding. */
@Pseudo
@Mixin(targets = "com.blamejared.controlling.client.NewKeyBindsScreen", remap = false)
public abstract class CollapsedControlsMixin {
    @Inject(method = "m_7856_()V", at = @At("RETURN"))
    private void sdbf$startCollapsed(CallbackInfo ci) {
        sdbf$collapseGroups();
    }

    @Inject(method = "filterKeys(Ljava/lang/String;)V", at = @At("RETURN"))
    private void sdbf$resetGroups(String search, CallbackInfo ci) {
        if (search.isEmpty()) sdbf$collapseGroups();
    }

    @Unique
    private void sdbf$collapseGroups() {
        if (!(((AccessKeyBindsScreen) this).controlling$getKeyBindsList() instanceof NewKeyBindsList list)) return;
        List<?> rows = list.m_6702_();
        // Leave flat sorts, conflict filters and search results alone.
        if (rows.isEmpty() || rows.size() != list.getAllEntries().size()
                || !(rows.get(0) instanceof INewCategoryEntry)) return;
        for (Object row : rows) {
            if (row instanceof INewCategoryEntry group) {
                group.dropdownKeybindings$setShow(false);
                group.dropdownKeybindings$updateName();
            }
        }
        rows.removeIf(NewKeyBindsList.KeyEntry.class::isInstance);
        list.m_93410_(0);
    }
}
