package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.client.model.PlayerModel;

@Pseudo
@Mixin(targets = {"org.confluence.lib.api.animation.third_person.PlayerGeoAnimatable"}, remap = false, priority = 1000)
public abstract class PlayerGeoAnimatableMixin {
    @Shadow protected PlayerModel<?> vanillaModel;
    @Unique private static final List<WeakReference<PlayerGeoAnimatableMixin>> sdbf$players = new ArrayList<>();
    @Unique private static final Runnable sdbf$dispatcher = PlayerGeoAnimatableMixin::sdbf$clearModels;

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean sdbf$weakListener(List<Runnable> listeners, Object capturedCallback) {
        synchronized (sdbf$players) {
            sdbf$players.removeIf(ref -> ref.get() == null);
            sdbf$players.add(new WeakReference<>(this));
            if (!listeners.contains(sdbf$dispatcher)) listeners.add(sdbf$dispatcher);
        }
        return true;
    }

    @Unique private static void sdbf$clearModels() {
        synchronized (sdbf$players) {
            var it = sdbf$players.iterator();
            while (it.hasNext()) {
                var owner = it.next().get();
                if (owner == null) it.remove();
                else owner.vanillaModel = null;
            }
        }
    }
}
