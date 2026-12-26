package com.tonywww.slashblade_sendims.worldgen.mega.airport;

/** Ordinary, non-ticking geometry. Sparse loot containers are fitted after the tile is complete. */
enum PortBlock {
    AIR, WHITE, LIGHT, GRAY, DARK, BLACK, BLUE, CYAN, SKY, RED, ORANGE, YELLOW, LIME, GREEN, PURPLE, BROWN,
    STONE, ROCK, SLATE, TILE, SMOOTH, BRICK, CUT, ICE, RUST, MUD, PALE, WOOD, OAK,
    METAL, STEEL, GRATE, PIPE, XPIPE, ZPIPE, CRATE,
    GLASS, FROST, AZURE, TINT, NIGHT, GOLD, AQUA,
    LAMP, BLUE_LAMP, AMBER, BAR, SLAB, TOP, RAIL_N, RAIL_E, UP_N, UP_E, UP_S, UP_W,
    RUBBLE, DUST, MOON_BRICK, MOON_TILE, FUEL, MARK, EDGE;
    static final PortBlock[] PALETTE=values();
}
