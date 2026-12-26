package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/**
 * Immutable blueprints shared by world generation and encounter lookup.
 * Positions are relative to the interchange, Y denotes the supporting block at deck + Y.
 * No piece, entity, tile entity or chunk ticket is created for an objective.
 */
public record FlightRoute(String id, String title, Kind kind, List<Node> nodes) {
    public enum Kind { PASSENGER, MAINTENANCE, CARGO, SECURITY, SCIENCE, POWER }
    public enum Mode {
        SWARM, CROSSFIRE, SIEGE, ELITE, RELAY, SEARCH, HOLD;
        public boolean combat() { return this != RELAY && this != SEARCH; }
    }
    public record Node(int x, int y, int z, int radius, Mode mode) {}
    public record Point(int course, int slot, FlightRoute route, Node node) {
        public boolean finale() { return slot == route.nodes.size()-1; }
        public int goal() { return route.nodes.size()-1; }
    }
    public FlightRoute {
        nodes = List.copyOf(nodes);
        if (id.isEmpty() || title.isEmpty() || nodes.size() < 4 || nodes.size() > 7
                || nodes.stream().filter(n -> n.mode.combat()).count() < 2
                || nodes.stream().allMatch(n -> n.mode.combat()))
            throw new IllegalArgumentException("Incomplete airfield route " + id);
        Mode last = nodes.get(nodes.size()-1).mode;
        if (last != Mode.SIEGE && last != Mode.ELITE)
            throw new IllegalArgumentException("Missing finale for " + id);
        Objects.requireNonNull(kind);
    }

    static FlightRoute route(String id, String name, Kind kind, Node... n) {
        return new FlightRoute(id, name, kind, List.of(n));
    }
    static Node node(int x, int y, int z, int r, Mode mode) {
        if (x < MoonField.WEST || x > MoonField.EAST || z < MoonField.NORTH || z > MoonField.SOUTH
                || r < 6 || r > 22 || y < PortTile.MIN || y > PortTile.MAX-2
                || Math.abs(x) <= 120+r && z <= 100+r && z >= -100-r)
            throw new IllegalArgumentException("Airfield encounter at " + x + "," + y + "," + z);
        return new Node(x,y,z,r,Objects.requireNonNull(mode));
    }

    private static List<FlightRoute> routes() {
        List<FlightRoute> out=new ArrayList<>();
        MissionsWestHall.add(out);
        MissionsEastHall.add(out);
        MissionsTransfer.add(out);
        MissionsSatellites.add(out);
        MissionsTrains.add(out);
        MissionsTower.add(out);
        MissionsFreight.add(out);
        MissionsAssembly.add(out);
        MissionsTestBeds.add(out);
        MissionsCustoms.add(out);
        MissionsRescue.add(out);
        MissionsEnergy.add(out);
        return List.copyOf(out);
    }

    // 64-metre cells. Each point appears in only the cells from which a player
    // can see its hint, and every tile that could contain part of its floor inlay.
    private static final int WIDTH=100, ROWS=98, RANGE=56;
    private static final Point[] NONE=new Point[0];
    private static final class Table {
        private static final List<FlightRoute> ALL=routes();
        private static final Point[][] COURSES=new Point[ALL.size()][];
        private static final Point[][] CELLS=new Point[WIDTH*ROWS][];
        static {
            var names=new HashSet<String>();
            var positions=new HashSet<Long>();
            List<List<Point>> groups=new ArrayList<>(CELLS.length);
            for(int i=0;i<CELLS.length;i++) groups.add(null);
            for(int i=0;i<ALL.size();i++){
                FlightRoute route=ALL.get(i);
                if(!names.add(route.id))throw new IllegalArgumentException("Duplicate route " + route.id);
                Point[] row=COURSES[i]=new Point[route.nodes.size()];
                for(int j=0;j<row.length;j++){
                    Node p=route.nodes.get(j);
                    int x=p.x-MoonField.WEST,z=p.z-MoonField.NORTH;
                    if(!positions.add(((long)x<<24)|((long)z<<8)|(p.y&255)))
                        throw new IllegalArgumentException("Shared airfield marker " + route.id);
                    Point q=row[j]=new Point(i,j,route,p);
                    for(int a=Math.max(0,(x-RANGE)>>6);a<=Math.min(WIDTH-1,(x+RANGE)>>6);a++)
                        for(int b=Math.max(0,(z-RANGE)>>6);b<=Math.min(ROWS-1,(z+RANGE)>>6);b++){
                            int k=b*WIDTH+a;
                            List<Point> group=groups.get(k);
                            if(group==null)groups.set(k,group=new ArrayList<>());
                            group.add(q);
                        }
                }
            }
            for(int i=0;i<CELLS.length;i++){
                var group=groups.get(i);
                CELLS[i]=group==null?NONE:group.toArray(Point[]::new);
            }
        }
    }

    /** Borrowed arrays. They never hold a level, a player, or per-instance state. */
    public static Point[] points(int index) {
        return index < 0 || index >= Table.COURSES.length ? NONE : Table.COURSES[index];
    }
    public static Point[] nearby(int x,int z) {
        int a=(x-MoonField.WEST)>>6,b=(z-MoonField.NORTH)>>6;
        return a<0||b<0||a>=WIDTH||b>=ROWS ? NONE : Table.CELLS[a+b*WIDTH];
    }

    static PortBlock center(Point p) {
        return p.finale()?AMBER:p.node.mode.combat()?LAMP:BLUE_LAMP;
    }

    static void inlay(PortTile tile) {
        for(Point p:nearby(tile.x0+8,tile.z0+8)) {
            Node q=p.node;
            if(!tile.near(q.x-3,q.z-3,q.x+3,q.z+3))continue;
            PortBlock accent=switch(p.route.kind){
                case PASSENGER->SKY;
                case MAINTENANCE->ORANGE;
                case CARGO->YELLOW;
                case SECURITY->RED;
                case SCIENCE->CYAN;
                case POWER->LIME;
            };
            // Broken annulus at the final cache, opposed teeth at an ambush,
            // a recessed cross at a relay. Only recolour the existing floor.
            for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){
                int x=q.x+dx,z=q.z+dz;
                PortBlock floor=tile.get(x,q.y,z);
                if(floor==null||floor==AIR)continue;
                int a=Math.abs(dx),b=Math.abs(dz);
                if(a+b==0){tile.set(x,q.y,z,center(p));continue;}
                if(!bearing(floor))continue;
                PortBlock mark=null;
                if(p.finale()) {
                    if(a+b==3&&a*b!=0)mark=accent;
                    else if(a+b==1)mark=DARK;
                    else if(a+b==2&&a*b==0)mark=AMBER;
                } else if(q.mode.combat()) {
                    if(a+b==1)mark=DARK;
                    if(a+b==3&&a!=0&&b<=1)mark=accent;
                    if(a+b==2&&b==0)mark=WHITE;
                } else if(q.mode==Mode.RELAY){
                    if(a+b==1)mark=accent;
                    if(a==1&&b==1)mark=DARK;
                } else if(a==1&&b==1)mark=accent;
                if(mark!=null)tile.set(x,q.y,z,mark);
            }
        }
    }

    private static boolean bearing(PortBlock k){
        return switch(k){
            case AIR, SLAB, TOP, BAR, UP_N, UP_E, UP_S, UP_W, RAIL_E, RAIL_N,
                 GLASS, FROST, AZURE, TINT, NIGHT, GOLD, AQUA, AMBER, LAMP, BLUE_LAMP -> false;
            default -> true;
        };
    }
}
