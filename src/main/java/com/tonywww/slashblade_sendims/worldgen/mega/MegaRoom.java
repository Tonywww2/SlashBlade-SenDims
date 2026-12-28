package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Only the interior of a real piece belongs to the level. Positions are in world space. */
public record MegaRoom(String site, String role, String kind, String boss, long id, int slot, BlockPos center,
                       BlockPos entry, BoundingBox box, Direction facing, int ports, int trail, int union,
                       ExpanseBridge.Span approach) {
    public MegaRoom(String site, String role, String kind, String boss, long id, int slot, BlockPos center,
                    BlockPos entry, BoundingBox box, Direction facing, int ports, int trail,
                    ExpanseBridge.Span approach) {
        this(site, role, kind, boss, id, slot, center, entry, box, facing, ports, trail, 0, approach);
    }

    public MegaRoom(String site, String role, String kind, String boss, long id, int slot, BlockPos center,
                    BlockPos entry, BoundingBox box, Direction facing, int ports, int trail) {
        this(site, role, kind, boss, id, slot, center, entry, box, facing, ports, trail, null);
    }

    public BlockPos local(int x, int y, int z) {
        return switch (facing) {
            case WEST -> center.offset(-z, y, x);
            case NORTH -> center.offset(-x, y, -z);
            case EAST -> center.offset(z, y, -x);
            default -> center.offset(x, y, z);
        };
    }

    // Joined faces belong to a single building. They are a subset of the actual open sockets.
    MegaRoom joined(int mask) {
        if ((mask & ~ports) != 0) throw new IllegalArgumentException("Join across sealed face in " + kind);
        return new MegaRoom(site,role,kind,boss,id,slot,center,entry,box,facing,ports,trail,mask,approach);
    }

    boolean sharedBay() { return kind.startsWith("district/bay_"); }
    boolean district() { return kind.startsWith("district/"); }
    int zone() { return trail & 15; }
    boolean hub() { return role.equals("hub"); }
    boolean battle() {
        return switch (role) {
            case "skirmish", "crossfire", "hold", "ambush", "elite", "vault" -> true;
            default -> false;
        };
    }

    boolean airside() { return role.equals("sortie"); }

    public boolean finale() {
        return role.equals("core") || role.equals("arena") &&
            (site.equals("tide") || site.equals("wax") || site.equals("dock"));
    }

    public boolean linked(int dx, int dz) {
        return ((ports | (ports >> 4)) & (dx > 0 ? 2 : dx < 0 ? 8 : dz > 0 ? 4 : 1)) != 0;
    }

    MegaRoom atHeight(int y) {
        return new MegaRoom(site,role,kind,boss,id,slot,center.above(y),entry.above(y),box.moved(0,y,0),facing,ports,trail,union,approach);
    }

    CompoundTag encode() {
        var t = new CompoundTag();
        t.putString("Site",site);
        t.putString("Role",role);
        t.putString("Room",kind);
        if (!boss.isEmpty()) t.putString("Boss",boss);
        t.putLong("Start",id);
        t.putInt("Slot",slot);
        t.putLong("Floor",center.asLong());
        t.putLong("Door",entry.asLong());
        t.putIntArray("Bounds",new int[]{box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ()});
        t.putByte("Face",(byte)facing.get2DDataValue());
        t.putByte("Open",(byte)ports);
        if(trail!=0)t.putByte("Trail",(byte)trail);
        if (union != 0) t.putByte("Union", (byte)union);
        if (approach != null) t.putIntArray("Approach", approach.save());
        return t;
    }

    static MegaRoom decode(CompoundTag tag) {
        int[] a = tag.getIntArray("Bounds");
        var face = Direction.from2DDataValue(tag.getByte("Face"));
        long id = tag.getLong("Start");
        var span = tag.contains("Approach") ? ExpanseBridge.Span.read(tag.getIntArray("Approach"), id, face) : null;
        return new MegaRoom(tag.getString("Site"),tag.getString("Role"),tag.getString("Room"),tag.getString("Boss"),
            id,tag.getInt("Slot"),BlockPos.of(tag.getLong("Floor")),BlockPos.of(tag.getLong("Door")),
            new BoundingBox(a[0],a[1],a[2],a[3],a[4],a[5]),face, tag.getByte("Open") & 255, tag.getByte("Trail") & 255, tag.getByte("Union") & 255, span);
    }
}
