package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** 一次 SA 施放的客户端状态：施放者、目标、配色、繁简档和开始时的位置朝向。 */
public final class SaInstance {
    public final SaScript script;
    public final int user;
    public final int target;
    public final BladeVfxStyle.Palette pal;
    /** 1 前期、2 中期、3 后期。 */
    public final int tier;
    /** 0 普通、1 Just、2 超 SA（{@code SlashArts.ArtsType} 序号减一）。 */
    public final int type;
    public final RandomSource random;
    public final Vec3 origin;
    public final Vec3 look;
    public final float yaw;
    final long start;
    int age = -1;
    boolean done;
    /** 时间轴自己记的位置（如挥斩那一刻的斩击中心）。 */
    public Vec3 mark;

    SaInstance(SaScript script, Entity user, Entity target, BladeVfxStyle.Palette pal, int tier, int type, long start) {
        this.script = script;
        this.user = user.getId();
        this.target = target == null ? -1 : target.getId();
        this.pal = pal;
        this.tier = tier;
        this.type = type;
        this.start = start;
        this.random = RandomSource.create(user.getId() * 31L + start);
        this.origin = user.position();
        this.look = user.getLookAngle();
        this.yaw = user.getYRot();
    }

    public Entity userEntity() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : mc.level.getEntity(user);
    }

    public Entity targetEntity() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null || target < 0 ? null : mc.level.getEntity(target);
    }

    /** 施放者当前位置（找不到时用开始时的位置）。 */
    public Vec3 userPos(float partialTick) {
        Entity e = userEntity();
        return e == null ? origin : e.getPosition(partialTick);
    }

    /** 水平朝向（开始时）。 */
    public Vec3 flatLook() {
        Vec3 f = new Vec3(look.x, 0, look.z);
        return f.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** 本地玩家是不是施放者。 */
    public boolean mine() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getId() == user;
    }

    public boolean late() {
        return tier >= 3;
    }

    public boolean mid() {
        return tier >= 2;
    }
}
