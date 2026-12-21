package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import com.elfmcys.yesstevemodel.*;

@Pseudo
@Mixin(targets = {"com.elfmcys.yesstevemodel.o0oO0ooOo0o0OOO0oo0Ooooo"}, remap = false, priority = 1000)
public abstract class YsmVectorMixin {
    @Unique private static final AtomicReferenceArray<oOoOoOOooOOO0OO0oooO00oO> sdbf$pool = new AtomicReferenceArray<>(32768);

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static O0o0OOO00000oO00O00oOOo0 sdbf$x(O0o0OOO00000oO00O00oOOo0 value) { return sdbf$share(value); }
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static O0o0OOO00000oO00O00oOOo0 sdbf$y(O0o0OOO00000oO00O00oOOo0 value) { return sdbf$share(value); }
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static O0o0OOO00000oO00O00oOOo0 sdbf$z(O0o0OOO00000oO00O00oOOo0 value) { return sdbf$share(value); }

    @Unique private static O0o0OOO00000oO00O00oOOo0 sdbf$share(O0o0OOO00000oO00O00oOOo0 value) {
        if (value == null || value.getClass() != oOoOoOOooOOO0OO0oooO00oO.class) return value;
        var constant = (oOoOoOOooOOO0OO0oooO00oO)value;
        float f = constant.Oo0Oo0o00O00Oo0OOoOOoooo();
        if (!Float.isFinite(f)) return value;
        int bits = Float.floatToRawIntBits(f);
        int hash = (bits ^ (bits >>> 16)) * 2146121005;
        int slot = (hash ^ (hash >>> 15)) & 32767;
        var cached = sdbf$pool.get(slot);
        if (cached != null && Float.floatToRawIntBits(cached.Oo0Oo0o00O00Oo0OOoOOoooo()) == bits) return cached;
        sdbf$pool.set(slot, constant);
        return constant;
    }
}
