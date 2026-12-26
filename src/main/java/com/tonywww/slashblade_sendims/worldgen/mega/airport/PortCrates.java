package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaRoom;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Locale;
import java.util.Map;
import static java.util.Map.entry;

/** Only a vanilla loot-table reference and its seed are stored until first access. */
public final class PortCrates {
    private PortCrates() {}
    private static final Direction[] FACING={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    private static final ResourceLocation[][] TABLES=new ResourceLocation[Kind.values().length][5];
    static {
        for(Kind kind:Kind.values())for(int i=0;i<5;i++){
            String name=kind.name().toLowerCase(Locale.ROOT);
            TABLES[kind.ordinal()][i]=new ResourceLocation("sdbf","chests/mega/port/"+name+"/"+(i+1));
        }
    }

    static void install(WorldGenLevel world,PortTile t,int originX,int originZ) {
        PortStores.fit(t,c->{
            var site=c.site();
            BlockPos pos=new BlockPos(originX+c.x(),MoonAirport.DECK+site.y()+1,originZ+c.z());
            place(world,pos,FACING[c.facing()],site.kind(),site.grade());
        });
    }

    // These recesses have an inward-facing opening in all variants of the same
    // Jigsaw room. Stair flights, doorways and combat panels remain clear.
    private record Stock(Kind kind,int... slots) {}
    private static final Map<String,Stock> ROOMS=Map.ofEntries(
            entry("lunar_express",new Stock(Kind.PASSENGER,-9,8,1)),
            entry("freight_incline",new Stock(Kind.CARGO,9,9,1)),
            entry("departure_lounge",new Stock(Kind.PASSENGER,-9,-6,1, 8,7,2)),
            entry("crescent_diner",new Stock(Kind.PASSENGER,9,-8,2, -9,3,1)),
            entry("quarantine",new Stock(Kind.SCIENCE,-7,-6,2, 8,9,1)),
            entry("baggage_sort",new Stock(Kind.CARGO,-9,-9,1, 4,9,2)),
            entry("boarding_sleeve",new Stock(Kind.PASSENGER,-9,7,1, 9,-7,2)),
            entry("engine_shop",new Stock(Kind.MAINTENANCE,-9,7,2, 9,-4,2)),
            entry("security_check",new Stock(Kind.SECURITY,-7,-7,3, 7,7,2, 9,-8,2)),
            entry("split_racks",new Stock(Kind.CARGO,-9,9,3, 9,-9,2, -9,-9,2)),
            entry("gate_ambush",new Stock(Kind.SECURITY,-9,-9,3, 9,-9,2, 9,9,2)),
            entry("cabin_drawbar",new Stock(Kind.PASSENGER,-9,9,3, 9,-4,2)),
            entry("belly_drawbar",new Stock(Kind.MAINTENANCE,-8,-9,3, 9,7,2)),
            entry("control_tower",new Stock(Kind.SCIENCE,-9,7,3, 7,-9,3)),
            entry("lost_property",new Stock(Kind.CARGO,9,9,3, -9,-9,3)),
            entry("nose_hangar",new Stock(Kind.MAINTENANCE,-8,-9,4, -8,9,3, 8,-9,3, 8,9,4)),
            entry("engine_hangar",new Stock(Kind.POWER,-8,-9,3, -8,9,4, 8,-9,4, 8,9,3)),
            entry("transfer_dock",new Stock(Kind.CARGO,-8,-9,4, -8,8,3, 8,-9,3, 8,8,4)),
            entry("arena",new Stock(Kind.SECURITY,-22,-22,4, 22,-22,4, -22,22,4, 22,22,5))
    );

    public static void room(WorldGenLevel world,BoundingBox clip,MegaRoom room) {
        String variant=room.kind();
        int cut=variant.lastIndexOf('_');
        if(cut<1)return;
        Stock stock=ROOMS.get(variant.substring(0,cut));
        if(stock==null)return;
        int[] a=stock.slots;
        for(int i=0;i<a.length;i+=3) {
            BlockPos p=room.local(a[i],1,a[i+1]);
            if(clip.isInside(p))
                place(world,p,a[i+1]<0?room.facing():room.facing().getOpposite(),stock.kind,a[i+2]);
        }
    }

    private static void place(WorldGenLevel world,BlockPos pos,Direction facing,Kind kind,int grade) {
        if(!world.isEmptyBlock(pos)||!world.isEmptyBlock(pos.above()))return;
        var ground=pos.below();
        if(!world.getBlockState(ground).isFaceSturdy(world,ground,Direction.UP))return;
        if(!world.setBlock(pos,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing),18))return;
        if(world.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity box){
            // Mix high X bits down as well: vanilla's loot RNG only keeps part of a long.
            long seed=world.getSeed()^pos.asLong()^0x6a09e667f3bcc909L;
            seed=(seed^(seed>>>30))*0xbf58476d1ce4e5b9L;
            seed=(seed^(seed>>>27))*0x94d049bb133111ebL;
            box.setLootTable(TABLES[kind.ordinal()][grade-1],(seed^(seed>>>31))|1L);
        }
    }
}
