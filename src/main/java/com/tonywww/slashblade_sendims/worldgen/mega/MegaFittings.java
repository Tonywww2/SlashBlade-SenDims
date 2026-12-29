package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.PortCrates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Permanent material cues, no ticking controllers, labels, invisible barriers or command blocks. */
final class MegaFittings {
    private MegaFittings() {}

    static boolean panel(String role) {
        return switch(role) {
            case "switch","alternate","sample","arena","fight","core" -> true;
            default -> false;
        };
    }

    static boolean fork(MegaRoom r) {
        return r.role().equals("alternate")&&r.site().equals("wax") || (r.role().equals("switch") && switch(r.site()) {
            case "rain","wax","ring" -> true;
            default -> false;
        }) || r.finale() && switch(r.site()) {
            case "wax","tide","ring","dock" -> true;
            default -> false;
        };
    }

    private static Block inlay(MegaRoom r,int side) {
        return switch(r.site()) {
            case "rain" -> side==0?Blocks.LIME_TERRACOTTA:Blocks.PURPLE_TERRACOTTA;
            case "ring" -> side==0?Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA:Blocks.RED_GLAZED_TERRACOTTA;
            case "dock" -> side==0?Blocks.WHITE_TERRACOTTA:Blocks.BLUE_GLAZED_TERRACOTTA;
            case "tide" -> side==0?Blocks.SMOOTH_STONE:Blocks.YELLOW_TERRACOTTA;
            case "wax" -> switch(MegaRewards.hiveType(r.id(),side)) {
                case "diamond" -> Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA;
                case "gold" -> Blocks.YELLOW_GLAZED_TERRACOTTA;
                case "redstone" -> Blocks.RED_GLAZED_TERRACOTTA;
                default -> Blocks.SMOOTH_STONE;
            };
            default -> Blocks.WAXED_CUT_COPPER;
        };
    }

    static int tideMark(MegaRoom r) {
        return Math.floorMod(Long.hashCode(r.id()^(r.id()>>>17)),3)-1;
    }

    private static Block tenon(int mark) {
        return mark<0?Blocks.PRISMARINE_BRICKS:mark>0?Blocks.DARK_PRISMARINE:Blocks.WHITE_TERRACOTTA;
    }

    private static void trail(WorldGenLevel world,BoundingBox clip,MegaRoom r) {
        if(r.trail()==0)return;
        Block band=switch(r.site()){
            case "well" -> Blocks.CALCITE;
            case "port" -> MoonAirport.named("ad_astra:desh_plating",Blocks.ORANGE_TERRACOTTA).getBlock();
            case "rain" -> Blocks.YELLOW_TERRACOTTA;
            case "wax" -> Blocks.YELLOW_GLAZED_TERRACOTTA;
            case "tide" -> Blocks.DARK_PRISMARINE;
            case "ring" -> Blocks.LIGHT_BLUE_TERRACOTTA;
            default -> Blocks.STRIPPED_SPRUCE_WOOD;
        };
        int radius=r.role().equals("arena")?24:11;
        int trail=r.trail();
        while(trail!=0){
            int i=Integer.numberOfTrailingZeros(trail);
            var d=Direction.from2DDataValue((i+2)&3);
            var at=r.center().above(i<4?0:16);
            // Keep the stairwell's mirrored open flights intact. Continue its line at the landing.
            int stop=r.role().equals("stair")?8:radius==24?16:4;
            for(int j=stop;j<=radius;j++) {
                BlockPos p=at.relative(d,j);
                if(!clip.isInside(p))continue;
                var state=world.getBlockState(p);
                if(state.hasBlockEntity()||!state.isFaceSturdy(world,p,Direction.UP))continue;
                put(world,clip,p,j==radius-1?Blocks.OCHRE_FROGLIGHT:band);
            }
            trail&=trail-1;
        }
    }

    static void place(WorldGenLevel world, BoundingBox clip, MegaRoom room, boolean supply) {
        var role=room.role();
        trail(world,clip,room);
        if(role.equals("porch")&&room.box().isInside(room.entry())) {
            // The open station portal has a triple light, distinct from the unlit return portal.
            for(int z=-3;z<=3;z++){
                put(world,clip,room.local(0,0,z),(z&1)==0?Blocks.SEA_LANTERN:Blocks.WHITE_CONCRETE);
            }
            for(int side:new int[]{-1,1})for(int y=1;y<=5;y++)
                put(world,clip,room.local(side*4,y,3),y==4?Blocks.SEA_LANTERN:Blocks.CYAN_CONCRETE);
        }
        if(panel(role)) {
            // Flush sockets leave the entire slash lane free, including the terminals.
            boolean main=room.finale();
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++) {
                if(Math.abs(x)+Math.abs(z)>2)continue;
                Block b=Math.abs(x)+Math.abs(z)==2?Blocks.POLISHED_BLACKSTONE_BRICKS:Blocks.WAXED_CUT_COPPER;
                if(x==0&&z==0)b=main?Blocks.AMETHYST_BLOCK:role.equals("fight")||role.equals("arena")?
                    Blocks.RED_GLAZED_TERRACOTTA:Blocks.OCHRE_FROGLIGHT;
                if(x!=0&&z==0&&fork(room))b=inlay(room,x>0?1:0);
                put(world,clip,room.local(x,0,z),b);
            }
        }
        if(role.equals("entry")) {
            for(int k=4;k<=10;k+=3)put(world,clip,room.local(0,0,k),Blocks.SEA_LANTERN);
        }
        if(room.site().equals("tide")&&(room.finale()||role.equals("switch")||role.equals("entry"))) {
            // The matching stone is set between the two lamp studs at all three locations.
            int z=role.equals("entry")?2:3;
            for(int x=-1;x<=1;x++)put(world,clip,room.local(x,0,z),x==0?tenon(tideMark(room)):Blocks.OCHRE_FROGLIGHT);
            if(role.equals("switch"))for(int x=-1;x<=1;x++)put(world,clip,room.local(x*2,0,0),tenon(x));
        }
        if(role.equals("switch")||role.equals("alternate")||role.equals("sample")) {
            // A separate ring around the moving part makes the two split halves of a hull legible.
            if(room.site().equals("dock"))for(int x:new int[]{-2,2})for(int z:new int[]{-2,2})
                put(world,clip,room.local(x,0,z),role.equals("sample")?Blocks.BLUE_ICE:
                    (role.equals("switch")== (x<0)?Blocks.RED_TERRACOTTA:Blocks.SMOOTH_STONE));
        }
        if(role.equals("gate")||role.equals("return")) {
            int z=role.equals("gate")?11:0;
            int width=role.equals("gate")?2:3;
            // Structure placement does not send a neighbour update to join adjacent bars.
            // Connect both ends along the width of the grille, including at chunk seams.
            var bars=Blocks.IRON_BARS.defaultBlockState();
            if(room.facing().getAxis()==Direction.Axis.Z)
                bars=bars.setValue(IronBarsBlock.EAST,true).setValue(IronBarsBlock.WEST,true);
            else bars=bars.setValue(IronBarsBlock.NORTH,true).setValue(IronBarsBlock.SOUTH,true);
            for(int x=-width;x<=width;x++) for(int y=1;y<=5;y++) {
                BlockPos p=room.local(x,y,z);
                if(clip.isInside(p)&&!world.getBlockState(p).is(Blocks.BEDROCK))world.setBlock(p,bars,18);
            }
            for(int x=-1;x<=1;x++)put(world,clip,room.local(x,0,z-1),x==0?Blocks.OCHRE_FROGLIGHT:Blocks.WAXED_CUT_COPPER);
        }
        if(role.equals("side")) {
            put(world,clip,room.local(-2,0,2),Blocks.CHISELED_POLISHED_BLACKSTONE);
            put(world,clip,room.local(-3,0,2),Blocks.OCHRE_FROGLIGHT);
        }
        if(room.site().equals("port"))PortCrates.room(world,clip,room);
        if(supply) {
            BlockPos p=room.local(-2,0,2);
            if(!clip.isInside(p)||world.getBlockState(p).is(Blocks.BEDROCK))return;
            world.setBlock(p,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP),18);
            if(world.getBlockEntity(p) instanceof RandomizableContainerBlockEntity barrel) {
                String table="sdbf:chests/mega/"+room.site()+"/supply";
                barrel.setLootTable(new ResourceLocation(table),world.getSeed()^p.asLong()^room.id());
            }
        }
    }

    private static void put(WorldGenLevel world,BoundingBox clip,BlockPos p,Block b) {
        if(clip.isInside(p)&&!world.getBlockState(p).is(Blocks.BEDROCK))world.setBlock(p,b.defaultBlockState(),18);
    }

    static boolean loaded(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    static void lit(ServerLevel level,MegaRoom room) {
        BlockPos p=room.center();
        if (!loaded(level, p)) return;
        // Visitors may have mined or replaced a panel before completing the encounter.
        var state = level.getBlockState(p);
        if (state.is(Blocks.AMETHYST_BLOCK) || state.is(Blocks.RED_TERRACOTTA)
                || state.is(Blocks.RED_GLAZED_TERRACOTTA) || state.is(Blocks.OCHRE_FROGLIGHT)
                || (room.site().equals("tide") && room.role().equals("switch") && state.is(tenon(0))))
            level.setBlock(p,Blocks.SEA_LANTERN.defaultBlockState(),3);
    }

    static void unseal(ServerLevel level,MegaRoom room) {
        boolean gate=room.role().equals("gate");
        if(!gate&&!room.role().equals("return"))return;
        int z=gate?11:0,r=gate?2:3;
        for(int x=-r;x<=r;x++) {
            var p=room.local(x,1,z);
            if(!loaded(level,p))continue;
            for(int y=0;y<5;y++) {
                BlockPos b=p.above(y);
                if(level.getBlockState(b).is(Blocks.IRON_BARS))
                    level.setBlock(b,Blocks.AIR.defaultBlockState(),18);
            }
        }
    }
}
