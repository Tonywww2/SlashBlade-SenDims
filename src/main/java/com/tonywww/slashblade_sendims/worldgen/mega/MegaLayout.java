package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import java.util.*;

/**
 * Constrained Jigsaw assembler. Select a feasible socket graph first, then sample weighted
 * pool elements for each role. All used Jigsaw faces, including both ends of every loop,
 * must really be adjacent, aligned and attachable before a single block can be placed.
 */
final class MegaLayout {
    private static final Direction[] NESW={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    private static final BlockPos SMALL=new BlockPos(11,1,11);
    private static final BlockPos BRIDGE=new BlockPos(4,1,3);
    private static final BlockPos DAIS=new BlockPos(24,1,24);
    private static final String PREFIX="sdbf:mega/";

    private record Cell(char type,BlockPos pos,int mask) {}
    private record Socket(String role,String pool,BlockPos center,BlockPos pivot,BlockPos max,
                          Direction facing,int ports,boolean supply) {
        boolean has(Direction dir,boolean high) {return (ports & bit(dir)<<(high?4:0))!=0;}
    }
    record Part(MegaRoom room,ResourceLocation template,BlockPos origin,Rotation rotation,boolean supply) {
        Part shifted(int y) { return new Part(room.atHeight(y),template,origin.above(y),rotation,supply); }
    }
    private final String site,boss;
    private final BlockPos base,entry;
    private final Rotation facing;
    private final List<Socket> sockets=new ArrayList<>();
    private final List<MegaRoom> rooms=new ArrayList<>();
    private final RandomSource rng;
    private final int radius;
    private final long id;

    private static int bit(Direction dir) {
        return switch(dir) {case NORTH -> 1; case EAST -> 2; case SOUTH -> 4; case WEST -> 8; default -> 0;};
    }
    private static int rotateMask(int mask,Rotation rot) {
        int result=0;
        for(Direction d:NESW){
            int b=bit(rot.rotate(d));
            if ((mask&bit(d))!=0)result|=b;
            if ((mask&(bit(d)<<4))!=0)result|=b<<4;
        }
        return result;
    }
    private static Rotation fromSouth(Direction dir) {
        return switch(dir) {case NORTH -> Rotation.CLOCKWISE_180;case EAST -> Rotation.COUNTERCLOCKWISE_90;
            case WEST -> Rotation.CLOCKWISE_90; default -> Rotation.NONE;};
    }
    private BlockPos world(BlockPos pos) {return base.offset(pos.rotate(facing));}
    private Direction randomFacing() {return NESW[rng.nextInt(4)];}
    private static Direction delta(BlockPos p,BlockPos q) {
        int dx=q.getX()-p.getX(),dz=q.getZ()-p.getZ();
        return Math.abs(dx)>Math.abs(dz) ? dx>0?Direction.EAST:Direction.WEST : dz>0?Direction.SOUTH:Direction.NORTH;
    }

    MegaLayout(String site, String code, BlockPos base, Rotation rot, int radius, RandomSource rng,
               BlockPos dais, String boss, int bossIndex) {
        this.site=site;this.base=base;this.facing=rot;this.radius=radius;this.rng=rng;
        this.boss=boss;this.id=base.asLong();
        int latch=Integer.parseInt(code,1,3,10), end=Integer.parseInt(code,3,5,10);
        int toArena=Integer.parseInt(code,5,7,10),gate=Integer.parseInt(code,7,9,10);
        var front=NESW[code.charAt(0)-'0'];
        var rear=NESW[code.charAt(9)-'0'];
        List<Cell> cells=new ArrayList<>();
        Map<BlockPos,Integer> byPos=new HashMap<>();
        for(int i=10;i<code.length();i+=5) {
            var p=new BlockPos((code.charAt(i+1)-'4')*30+15,(code.charAt(i+3)-'0')*16,(code.charAt(i+2)-'4')*30+15);
            byPos.put(p,cells.size());
            cells.add(new Cell(code.charAt(i),p,Character.digit(code.charAt(i+4),16)));
        }
        this.entry=world(cells.get(0).pos.relative(front,16).above());
        // A material seam follows the ordered spine through each fork. Store both mouths
        // of every connection, including stair landings, in local coordinates first.
        int[] trail=new int[cells.size()];
        int terminal=toArena;
        for(int i=0;i<cells.size();i++)if(cells.get(i).type=='C'){terminal=i;break;}
        if(terminal>=cells.size())throw new IllegalArgumentException("Missing terminal");
        trail[0]|=bit(front);
        for(int i=0;i<terminal;i++){
            BlockPos p=cells.get(i).pos, q=cells.get(i+1).pos;
            if(p.getY()!=q.getY())continue;
            var d=delta(p,q);
            trail[i]|=bit(d);
            trail[i+1]|=bit(d.getOpposite());
        }
        if(terminal==toArena)trail[terminal]|=bit(delta(cells.get(terminal).pos,dais));
        int supplies=0;
        boolean sample=false;
        for(int i=0;i<cells.size();i++) {
            Cell n=cells.get(i);
            if (n.type=='U') continue;
            String role=switch(n.type) {
                case 'E' -> "entry"; case 'F' -> "fight"; case 'D' -> "side"; case 'S' -> "switch";
                case 'T' -> "alternate"; case 'C' -> "core"; case 'L' -> "stair";
                case 'H' -> "hall"; default -> throw new IllegalArgumentException("Unknown room role "+n.type);
            };
            int mask=n.mask;
            var dir=randomFacing();
            if(role.equals("side")&&site.equals("dock")&&!sample) {role="sample";sample=true;}
            String pool=role.equals("alternate")&&site.equals("wax")?"switch":role;
            if(i==0||i==gate) {
                dir=i==0?front:rear;
                if(i!=0)role="gate";
                mask|=bit(dir);
            }
            boolean stairs=n.type=='L';
            if (stairs) {
                int upper=byPos.get(n.pos.above(16));
                mask|=cells.get(upper).mask<<4;
                trail[i]|=trail[upper]<<4;
            }
            add(new Socket(role,pool,n.pos,SMALL,new BlockPos(22,stairs?29:13,22),dir,mask,
                role.equals("hall")&&supplies++<2),trail[i]);
        }
        for(int i=0;i<cells.size();i++) {
            Cell n=cells.get(i);
            if(i==0||i==gate) {
                var d=i==0?front:rear;
                add(new Socket("porch","porch",n.pos.relative(d,15),BRIDGE,new BlockPos(8,7,6),d,bit(d.getOpposite()),false));
            }
            for (Direction d:NESW) {
                if ((n.mask&bit(d))==0)continue;
                Integer j=byPos.get(n.pos.relative(d,30));
                if(j==null) {
                    if(i!=toArena || d!=delta(n.pos,dais))throw new IllegalArgumentException("Disconnected arena");
                    BlockPos begin=n.pos.relative(d,12);
                    int side=delta(begin.relative(d,8),dais.relative(d.getOpposite(),24))==d.getCounterClockWise()?1:-1;
                    add(new Socket("link","elbow_"+(side==1?1:0),begin,new BlockPos(side==1?4:19,1,0),new BlockPos(23,7,8),
                        d,bit(d)|bit(d.getOpposite()),false));
                    add(new Socket("arena","arena_"+bossIndex,dais,DAIS,new BlockPos(48,31,48),d.getOpposite(),bit(d.getOpposite()),false),
                        terminal==toArena?bit(d.getOpposite()):0);
                } else if (i<j) {
                    boolean shortcut=i==latch && j==end || i==end && j==latch;
                    // A return corridor faces from the release handle towards its shallow end.
                    var face=shortcut && j==latch?d.getOpposite():d;
                    add(new Socket(shortcut?"return":"link","link",n.pos.relative(d,15),BRIDGE,new BlockPos(8,10,6),
                        face,bit(d)|bit(d.getOpposite()),false));
                }
            }
        }
    }

    private void add(Socket s) {add(s,0);}

    private void add(Socket s,int trail) {
        Direction dir=facing.rotate(s.facing);
        Rotation r=fromSouth(dir);
        BlockPos c=world(s.center),lo=c.subtract(s.pivot.rotate(r));
        var box=BoundingBox.fromCorners(lo,lo.offset(s.max.rotate(r)));
        rooms.add(new MegaRoom(site,s.role,s.pool,boss,id,rooms.size(),c,entry,box,dir,rotateMask(s.ports,facing),rotateMask(trail,facing)));
        sockets.add(s);
    }

    List<MegaRoom> rooms() {return rooms;}

    boolean fits() {
        for(var room:rooms) {
            var b=room.box();
            long x=Math.max(Math.abs(b.maxX()-base.getX()),Math.abs(b.minX()-base.getX()));
            long z=Math.max(Math.abs(b.maxZ()-base.getZ()),Math.abs(b.minZ()-base.getZ()));
            if(x*x+z*z>radius*radius)return false;
        }
        return true;
    }

    List<Part> assemble(Structure.GenerationContext context) {
        var manager=context.structureTemplateManager();
        var registry=context.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        List<Part> out=new ArrayList<>(rooms.size());
        Set<ResourceLocation> used=new HashSet<>();
        Set<String> families=new HashSet<>();
        Map<BlockPos,StructureBlockInfo> connectors=new HashMap<>();
        Map<String,StructureTemplatePool> pools=new HashMap<>();
        for(int i=0;i<rooms.size();i++) {
            var s=sockets.get(i);var room=rooms.get(i);
            var pool=pools.computeIfAbsent(s.pool,key -> registry.get(new ResourceLocation(PREFIX+site+"/"+key)));
            if(pool==null||pool.size()==0)return List.of();
            ResourceLocation id=choose(pool,s.pool,used,families);
            if(id==null)return List.of();
            var template=manager.get(id).orElse(null);
            if(template==null)return List.of();
            var size=template.getSize();
            if(size.getX()!=s.max.getX()+1||size.getY()!=s.max.getY()+1||size.getZ()!=s.max.getZ()+1)return List.of();
            var rot=fromSouth(room.facing());
            var origin=room.center().subtract(s.pivot.rotate(rot));
            int count=0;
            for(var port:MegaBlocks.of(template).jigsaws()) {
                var state=port.state().rotate(rot);
                var p=origin.offset(port.pos().rotate(rot));
                var d=JigsawBlock.getFrontFacing(state);
                int bit=bit(d)<<(p.getY()>room.center().getY()+10?4:0);
                if((room.ports()&bit)==0)continue;
                if(connectors.put(p,new StructureBlockInfo(p,state,port.nbt()))!=null)return List.of();
                count++;
            }
            if(count!=Integer.bitCount(room.ports()))return List.of();
            var named=new MegaRoom(site,room.role(),id.getPath().substring(id.getPath().lastIndexOf('/')+1),
                boss,room.id(),room.slot(),room.center(),entry,room.box(),room.facing(),room.ports(),room.trail());
            out.add(new Part(named,id,origin,rot,s.supply));
        }
        for(var a:connectors.values()) {
            var b=connectors.get(a.pos().relative(JigsawBlock.getFrontFacing(a.state())));
            if(b==null||!JigsawBlock.canAttach(a,b))return List.of();
        }
        // Only a validated pair of existing faces may become an internal doorway.
        return MegaInterior.join(out,connectors);
    }

    private ResourceLocation choose(StructureTemplatePool pool,String group,Set<ResourceLocation> used,Set<String> families) {
        ResourceLocation best=null;
        int score=-1;
        for(var element:pool.getShuffledTemplates(rng)) {
            if(!(element instanceof SinglePoolElement single))continue;
            var loc=single.template.left().orElse(null);
            if(loc==null)continue;
            String key=loc.getPath();
            String family=key.substring(0,Math.max(0,key.lastIndexOf('_')));
            int priority=used.contains(loc)?0:families.contains(family)?1:2;
            if(priority>score) {best=loc;score=priority;}
            if(priority==2)break;
        }
        if(best==null || score==0 && group.equals("fight"))return null;
        used.add(best);
        String path=best.getPath();
        families.add(path.substring(0,Math.max(0,path.lastIndexOf('_'))));
        return best;
    }
}
