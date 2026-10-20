package com.voidclip.world;

import com.voidclip.block.DecorDoorBlock;
import com.voidclip.block.FluorescentLightBlock;
import com.voidclip.block.HubDoorBlock;
import com.voidclip.level.BackroomsLevel;
import com.voidclip.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Column-at-a-time generation for every level. Everything is a pure function of (seed, x, z), so
 * chunks agree with their neighbours without ever looking at them.
 *
 * Vertical layout: y=0 substrate, filler up to FLOOR-1, floor at FLOOR, open space FLOOR+1..FLOOR+h,
 * ceiling at FLOOR+h+1, filler above, substrate cap at FLOOR+h+5.
 */
public final class LevelGenerators {
    public static final int FLOOR = 8;

    private LevelGenerators() {}

    public static void generate(ChunkAccess chunk, long seed) {
        G g = new G(chunk, seed);
        int x0 = chunk.getPos().getMinBlockX();
        int z0 = chunk.getPos().getMinBlockZ();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = x0 + lx, wz = z0 + lz;
                int inBand = Math.floorMod(wx, BackroomsLevel.BAND);
                if (inBand < 2 || inBand >= BackroomsLevel.BAND - 2) {
                    g.fill(wx, wz, 0, FLOOR + 72, P.SUBSTRATE);
                    continue;
                }
                column(BackroomsLevel.at(wx), g, wx, wz);
            }
        }
    }

    private static void column(BackroomsLevel level, G g, int wx, int wz) {
        switch (level) {
            case LEVEL_0 -> g.maze(S.L0, wx, wz);
            case LEVEL_1 -> warehouse(g, wx, wz);
            case LEVEL_2 -> pipes(g, wx, wz);
            case LEVEL_3 -> electrical(g, wx, wz);
            case LEVEL_4 -> office(g, wx, wz);
            case LEVEL_5 -> hotel(g, wx, wz);
            case LEVEL_6 -> g.maze(S.L6, wx, wz);
            case LEVEL_7 -> g.maze(S.L7, wx, wz);
            case LEVEL_8 -> g.maze(S.L8, wx, wz);
            case LEVEL_9 -> g.maze(S.L9, wx, wz);
            case LEVEL_10 -> neighborhood(g, wx, wz);
            case LEVEL_11 -> skyscraper(g, wx, wz);
            case LEVEL_37 -> pools(g, wx, wz);
            case LEVEL_94 -> carnival(g, wx, wz);
            case LEVEL_188 -> library(g, wx, wz);
            case LEVEL_324 -> vastPools(g, wx, wz);
            case LEVEL_999 -> consoles(g, wx, wz);
            case LEVEL_3999 -> g.maze(S.L3999, wx, wz);
            case LEVEL_END -> corridor(g, wx, wz);
            case HUB -> hub(g, wx, wz);
        }
    }

    // ---------------------------------------------------------------- level 1: warehouse

    private static void warehouse(G g, int wx, int wz) {
        Cell c = g.maze(S.L1, wx, wz);
        int h = S.L1.h;
        if (c.ox <= 1 && c.oz <= 1) {
            g.column(wx, wz, h, P.CONCRETE);
            return;
        }
        if (!c.wall && c.kind == 0 && g.r(c.cx, c.cz, 209) < 0.45 && c.ox >= 5 && c.ox <= 9 && c.oz >= 5 && c.oz <= 8) {
            int stack = 1 + (int) (g.r(wx, wz, 210) * 3);
            g.fill(wx, wz, FLOOR + 1, FLOOR + stack, Blocks.BARREL.defaultBlockState());
        }
        if (!c.wall && c.kind == 0 && g.r(c.cx, c.cz, 211) < 0.35 && c.oz >= 15 && c.oz <= 16 && c.ox >= 3 && c.ox <= 20) {
            // shelving: bars as uprights, planks as shelves
            for (int y = FLOOR + 1; y <= FLOOR + 7; y++) {
                g.set(wx, y, wz, (y - FLOOR) % 3 == 0 ? Blocks.SPRUCE_SLAB.defaultBlockState()
                        : (c.ox % 4 == 3 ? Blocks.IRON_BARS.defaultBlockState() : Blocks.AIR.defaultBlockState()));
            }
        }
    }

    // ---------------------------------------------------------------- level 2: maintenance tunnels

    private static void pipes(G g, int wx, int wz) {
        Cell c = g.maze(S.L2, wx, wz);
        if (c.wall) return;
        int top = FLOOR + S.L2.h;
        if (c.oz == 1) {
            g.set(wx, top, wz, P.PIPE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        } else if (c.ox == 1) {
            g.set(wx, top, wz, P.PIPE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        if (c.ox == 3 && c.oz == 3 && g.r(c.cx, c.cz, 312) < 0.2) {
            g.set(wx, FLOOR, wz, Blocks.IRON_TRAPDOOR.defaultBlockState()); // floor drain. Dry.
        }
    }

    // ---------------------------------------------------------------- level 3: electrical station

    private static void electrical(G g, int wx, int wz) {
        Cell c = g.maze(S.L3, wx, wz);
        if (c.wall && g.r(wx, wz, 409) < 0.18) {
            g.set(wx, FLOOR + 2, wz, Blocks.WAXED_OXIDIZED_COPPER_GRATE.defaultBlockState());
            g.set(wx, FLOOR + 3, wz, Blocks.WAXED_OXIDIZED_COPPER_GRATE.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- level 4: office

    private static void office(G g, int wx, int wz) {
        Cell c = g.maze(S.L4, wx, wz);
        if (c.wall || c.kind != 0 || g.r(c.cx, c.cz, 509) > 0.75) return;
        int ox = c.ox, oz = c.oz;
        boolean px = (ox == 2 || ox == 6 || ox == 10) && oz >= 2 && oz <= 10 && (oz - 2) % 4 != 2;
        boolean pz = (oz == 2 || oz == 6 || oz == 10) && ox >= 2 && ox <= 10 && (ox - 2) % 4 != 2;
        if (px || pz) {
            g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
            return;
        }
        if ((ox == 3 || ox == 7) && (oz == 4 || oz == 8)) {
            g.set(wx, FLOOR + 1, wz, Blocks.BIRCH_PLANKS.defaultBlockState());
            g.set(wx, FLOOR + 2, wz, P.COMPUTER.setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        } else if ((ox == 4 || ox == 8) && (oz == 4 || oz == 8) && g.r(wx, wz, 510) < 0.6) {
            g.set(wx, FLOOR + 1, wz, Blocks.SPRUCE_STAIRS.defaultBlockState()); // a chair, pushed out, as if someone just left
        }
    }

    // ---------------------------------------------------------------- level 5: hotel

    private static void hotel(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_5.height();
        int oz = Math.floorMod(wz, 14);
        int ox = Math.floorMod(wx, 160);
        boolean corrZ = oz >= 1 && oz <= 4;
        boolean corrX = ox >= 1 && ox <= 4;
        g.shell(wx, wz, h, P.HOTEL_CARPET, P.CONCRETE, P.CEILING);
        if (corrZ || corrX) {
            if ((corrZ && oz == 2 && Math.floorMod(wx, 7) == 3) || (!corrZ && ox == 2 && Math.floorMod(wz, 7) == 3)) {
                g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 551) < 0.06));
            }
            return;
        }
        g.column(wx, wz, h, P.HOTEL_WALLPAPER);
        boolean doorRow = (oz == 0 || oz == 5) && ox > 5 && Math.floorMod(wx, 6) == 3;
        if (doorRow) {
            Direction facing = oz == 0 ? Direction.SOUTH : Direction.NORTH;
            double v = g.r(wx, wz, 552);
            BlockState door = v < 1 / 600.0 ? P.EXIT : v < 1 / 600.0 + 1 / 800.0 ? P.HUB_DOOR : P.HOTEL_DOOR;
            g.door(wx, wz, door, facing);
        }
    }

    // ---------------------------------------------------------------- level 10: neighborhood

    private static void neighborhood(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_10.height();
        int t = 48;
        int ox = Math.floorMod(wx, t), oz = Math.floorMod(wz, t);
        boolean road = ox < 7 || oz < 7;
        boolean sidewalk = !road && (ox < 9 || oz < 9);
        BlockState floor;
        if (road) {
            boolean line = (ox == 3 && oz >= 7 && Math.floorMod(wz, 4) < 2) || (oz == 3 && ox >= 7 && Math.floorMod(wx, 4) < 2);
            floor = line ? Blocks.YELLOW_CONCRETE.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState();
        } else {
            floor = sidewalk ? Blocks.SMOOTH_STONE.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
        }
        g.shell(wx, wz, h, floor, Blocks.DIRT.defaultBlockState(), P.SUBSTRATE);

        if ((ox == 8 && oz == 8) || (ox == 40 && oz == 8)) {
            g.fill(wx, wz, FLOOR + 1, FLOOR + 5, Blocks.DARK_OAK_FENCE.defaultBlockState());
            g.set(wx, FLOOR + 6, wz, g.light(P.LIGHT, ox == 40));
            return;
        }
        boolean inHouse = ox >= 15 && ox <= 40 && oz >= 15 && oz <= 38;
        if (!inHouse) return;
        g.set(wx, FLOOR, wz, Blocks.OAK_PLANKS.defaultBlockState());
        boolean edge = ox == 15 || ox == 40 || oz == 15 || oz == 38;
        if (edge) {
            g.column(wx, wz, 5, Blocks.WHITE_CONCRETE.defaultBlockState());
            int along = (ox == 15 || ox == 40) ? oz : ox;
            boolean corner = (ox == 15 || ox == 40) && (oz == 15 || oz == 38);
            if (!corner && Math.floorMod(along, 5) == 2) {
                g.fill(wx, wz, FLOOR + 2, FLOOR + 3, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
            }
            if (oz == 15 && ox == 27) {
                // Every house is the same house. Very rarely, it isn't.
                int tx = Math.floorDiv(wx, t), tz = Math.floorDiv(wz, t);
                double v = g.r(tx, tz, 1001);
                g.door(wx, wz, v < 1 / 80.0 ? P.EXIT : P.HOTEL_DOOR, Direction.NORTH);
            }
        }
        int ridge = Math.min(oz - 15, 38 - oz) / 3;
        g.set(wx, FLOOR + 6, wz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        g.set(wx, FLOOR + 6 + ridge, wz, Blocks.DARK_OAK_PLANKS.defaultBlockState());
    }

    // ---------------------------------------------------------------- level 11: skyscraper

    private static void skyscraper(G g, int wx, int wz) {
        Cell c = g.maze(S.L11, wx, wz);
        int s = S.L11.cell, h = S.L11.h;
        if (c.wall) {
            boolean post = c.ox == 0 && c.oz == 0;
            if (!post) {
                for (int y = FLOOR + 1; y <= FLOOR + h; y++) {
                    int band = (y - FLOOR) % 10;
                    if (band >= 3 && band <= 7) g.set(wx, y, wz, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
                }
            }
            return;
        }
        int d = Math.min(Math.min(c.ox, c.oz), Math.min(s - c.ox, s - c.oz));
        if (d <= 2) {
            for (int k = 10; k < h; k += 10) {
                g.set(wx, FLOOR + k, wz, P.CONCRETE);
                if (d == 2) g.set(wx, FLOOR + k + 1, wz, Blocks.IRON_BARS.defaultBlockState());
                if (d == 1 && Math.floorMod(c.ox + c.oz, 6) == 0) g.set(wx, FLOOR + k - 1, wz, g.light(P.LIGHT, false));
            }
        }
    }

    // ---------------------------------------------------------------- level 37: pool rooms

    private static void pools(G g, int wx, int wz) {
        Cell c = g.maze(S.L37, wx, wz);
        int s = S.L37.cell;
        if (c.wall || c.kind != 0) return;
        if (g.r(c.cx, c.cz, 3709) < 0.6 && c.ox >= 2 && c.ox <= s - 2 && c.oz >= 2 && c.oz <= s - 2) {
            g.set(wx, FLOOR - 1, wz, P.POOL_TILE);
            g.set(wx, FLOOR, wz, P.WATER);
        }
    }

    // ---------------------------------------------------------------- level 94: carnival

    private static void carnival(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_94.height();
        int t = 40;
        int ox = Math.floorMod(wx, t), oz = Math.floorMod(wz, t);
        int tx = Math.floorDiv(wx, t), tz = Math.floorDiv(wz, t);
        boolean path = ox < 4 || oz < 4;
        g.shell(wx, wz, h, path ? Blocks.DIRT_PATH.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState(),
                Blocks.DIRT.defaultBlockState(), P.SUBSTRATE);
        double kind = g.r(tx, tz, 9401);
        if (kind < 0.6) {
            if (ox < 10 || ox > 26 || oz < 10 || oz > 26) return;
            int d = Math.min(Math.min(ox - 10, 26 - ox), Math.min(oz - 10, 26 - oz));
            boolean entrance = oz == 10 && ox >= 17 && ox <= 19;
            if (d == 0 && !entrance) g.column(wx, wz, 5, P.STRIPE);
            g.set(wx, FLOOR + 6 + d, wz, d == 8 ? g.light(P.EMERGENCY, true) : P.STRIPE);
            if (entrance) g.set(wx, FLOOR + 6, wz, P.STRIPE);
        } else if (kind < 0.9) {
            if (ox < 6 || ox > 14 || oz < 30 || oz > 34) return;
            boolean corner = (ox == 6 || ox == 14) && (oz == 30 || oz == 34);
            if (corner) g.fill(wx, wz, FLOOR + 1, FLOOR + 3, Blocks.DARK_OAK_FENCE.defaultBlockState());
            if (oz == 30) g.set(wx, FLOOR + 1, wz, Blocks.RED_CONCRETE.defaultBlockState());
            if (oz == 30 && ox == 10 && g.r(tx, tz, 9402) < 0.3) g.set(wx, FLOOR + 2, wz, Blocks.LANTERN.defaultBlockState());
            g.set(wx, FLOOR + 4, wz, P.STRIPE);
        }
    }

    // ---------------------------------------------------------------- level 188: library

    private static void library(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_188.height();
        int ox = Math.floorMod(wx, 24), oz = Math.floorMod(wz, 24);
        boolean mainAisle = ox < 3 || oz < 3;
        boolean shelf = !mainAisle && Math.floorMod(oz, 4) <= 1 && Math.floorMod(ox, 12) != 7;
        g.shell(wx, wz, h, Blocks.DARK_OAK_PLANKS.defaultBlockState(), P.CONCRETE, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        if (shelf) {
            g.column(wx, wz, h, Blocks.BOOKSHELF.defaultBlockState());
            if (Math.floorMod(oz, 4) == 1 && Math.floorMod(ox, 6) == 3) {
                double v = g.r(wx, wz, 18801);
                if (v < 1 / 900.0) g.door(wx, wz, P.EXIT, Direction.SOUTH);
                else if (v < 1 / 900.0 + 1 / 700.0) g.door(wx, wz, P.HUB_DOOR, Direction.SOUTH);
            }
            return;
        }
        if (mainAisle && ((ox == 1 && Math.floorMod(wz, 8) == 4) || (oz == 1 && Math.floorMod(wx, 8) == 4))) {
            g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 18802) < 0.08));
        }
    }

    // ---------------------------------------------------------------- level 324: the vast pools

    private static void vastPools(G g, int wx, int wz) {
        Cell c = g.maze(S.L324, wx, wz);
        int s = S.L324.cell;
        if (c.ox <= 2 && c.oz <= 2) {
            g.column(wx, wz, S.L324.h, P.CERAMIC);
            return;
        }
        if (c.wall || c.kind != 0) return;
        if (g.r(c.cx, c.cz, 32409) < 0.7 && c.ox >= 8 && c.ox <= s - 8 && c.oz >= 8 && c.oz <= s - 8) {
            int e = Math.min(Math.min(c.ox - 8, s - 8 - c.ox), Math.min(c.oz - 8, s - 8 - c.oz));
            int depth = e < 2 ? 1 : e < 5 ? 2 : 3;
            g.set(wx, FLOOR - depth, wz, P.POOL_TILE);
            g.fill(wx, wz, FLOOR - depth + 1, FLOOR, P.WATER);
        }
    }

    // ---------------------------------------------------------------- level 999: console room

    private static void consoles(G g, int wx, int wz) {
        Cell c = g.maze(S.L999, wx, wz);
        int s = S.L999.cell;
        if (c.wall || c.kind != 0) return;
        if (c.ox == 1 && c.oz >= 2 && c.oz <= s - 2 && c.westWall) {
            g.set(wx, FLOOR + 1, wz, P.CONSOLE.setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        } else if (c.oz == 1 && c.ox >= 2 && c.ox <= s - 2 && c.northWall && c.ox != s / 2) {
            g.set(wx, FLOOR + 1, wz, P.CONSOLE.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        } else if (c.ox >= 5 && c.ox <= 6 && c.oz >= 5 && c.oz <= 6) {
            g.set(wx, FLOOR + 1, wz, P.CONSOLE.setValue(HorizontalDirectionalBlock.FACING, c.ox == 5 ? Direction.WEST : Direction.EAST));
            if ((c.ox + c.oz) % 2 == 0) {
                g.set(wx, FLOOR + 2, wz, P.COMPUTER.setValue(HorizontalDirectionalBlock.FACING, c.oz == 5 ? Direction.NORTH : Direction.SOUTH));
            }
        }
    }

    // ---------------------------------------------------------------- level !: the corridor

    private static void corridor(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_END.height();
        int oz = Math.floorMod(wz, 64);
        boolean interior = oz >= 1 && oz <= 5;
        g.shell(wx, wz, h, P.DARK_CONCRETE, P.CONCRETE, P.CONCRETE);
        if (!interior) {
            g.column(wx, wz, h, P.CONCRETE);
            if (oz == 0 && Math.floorMod(wx, 1024) == 512) g.door(wx, wz, P.EXIT, Direction.SOUTH);
            return;
        }
        if (oz == 3 && Math.floorMod(wx, 9) == 4) {
            g.set(wx, FLOOR + h + 1, wz, g.light(P.EMERGENCY, g.r(wx, wz, 6601) < 0.3));
        }
    }

    // ---------------------------------------------------------------- the hub

    private static void hub(G g, int wx, int wz) {
        int h = BackroomsLevel.HUB.height();
        int ox = Math.floorMod(wx, 40), oz = Math.floorMod(wz, 40);
        boolean wall = ox == 0 || oz == 0 || oz == 39;
        boolean gap = ox == 0 && oz >= 18 && oz <= 20;
        g.shell(wx, wz, h, P.CONCRETE, P.CONCRETE, P.CEILING);
        if (wall && !gap) {
            g.column(wx, wz, h, P.WALLPAPER);
            if (oz == 0 && ox >= 2 && ox <= 38 && (ox - 2) % 2 == 0) {
                int i = (ox - 2) / 2;
                if (i < BackroomsLevel.CHAIN.size()) {
                    BlockState door = P.HUB_DOOR.setValue(HubDoorBlock.LEVEL, BackroomsLevel.CHAIN.get(i).ordinal());
                    g.door(wx, wz, door, Direction.SOUTH);
                }
            }
            return;
        }
        if (!wall && ox % 5 == 2 && oz % 5 == 2) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, false));
    }

    // ================================================================ machinery

    /** Lazily resolved block states. Only touched after registries are frozen. */
    private static final class P {
        static final BlockState SUBSTRATE = ModBlocks.SUBSTRATE.get().defaultBlockState();
        static final BlockState WALLPAPER = ModBlocks.YELLOW_WALLPAPER.get().defaultBlockState();
        static final BlockState WET_CARPET = ModBlocks.WET_CARPET.get().defaultBlockState();
        static final BlockState CEILING = ModBlocks.CEILING_TILE.get().defaultBlockState();
        static final BlockState CONCRETE = ModBlocks.BACKROOMS_CONCRETE.get().defaultBlockState();
        static final BlockState DARK_CONCRETE = ModBlocks.DARK_CONCRETE.get().defaultBlockState();
        static final BlockState WAREHOUSE_FLOOR = ModBlocks.WAREHOUSE_FLOOR.get().defaultBlockState();
        static final BlockState INDUSTRIAL = ModBlocks.INDUSTRIAL_PANEL.get().defaultBlockState();
        static final BlockState CERAMIC = ModBlocks.CERAMIC_TILE.get().defaultBlockState();
        static final BlockState POOL_TILE = ModBlocks.POOL_TILE.get().defaultBlockState();
        static final BlockState HOTEL_CARPET = ModBlocks.HOTEL_CARPET.get().defaultBlockState();
        static final BlockState HOTEL_WALLPAPER = ModBlocks.HOTEL_WALLPAPER.get().defaultBlockState();
        static final BlockState OFFICE_CARPET = ModBlocks.OFFICE_CARPET.get().defaultBlockState();
        static final BlockState OFFICE_WALL = ModBlocks.OFFICE_WALL.get().defaultBlockState();
        static final BlockState STRIPE = ModBlocks.CARNIVAL_STRIPE.get().defaultBlockState();
        static final BlockState PIPE = ModBlocks.PIPE.get().defaultBlockState();
        static final BlockState LIGHT = ModBlocks.FLUORESCENT_LIGHT.get().defaultBlockState();
        static final BlockState EMERGENCY = ModBlocks.EMERGENCY_LIGHT.get().defaultBlockState();
        static final BlockState COMPUTER = ModBlocks.DEAD_COMPUTER.get().defaultBlockState();
        static final BlockState CONSOLE = ModBlocks.CONSOLE.get().defaultBlockState();
        static final BlockState HOTEL_DOOR = ModBlocks.HOTEL_DOOR.get().defaultBlockState();
        static final BlockState EXIT = ModBlocks.EXIT_DOOR.get().defaultBlockState();
        static final BlockState HUB_DOOR = ModBlocks.HUB_DOOR.get().defaultBlockState();
        static final BlockState WATER = Blocks.WATER.defaultBlockState();
        static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
    }

    /** Maze styles. Cells are walled on their west and north edges; doorways are cut in the middle. */
    private static final class S {
        static final Style L0 = new Style(100, 8, 5).walls(0.48, 0.45).blocks(P.WET_CARPET, P.WALLPAPER, P.CEILING, P.CONCRETE)
                .lights(P.LIGHT, 0.8, 4, 0.04).specials(1 / 1400.0, 1 / 1100.0);
        static final Style L1 = new Style(200, 24, BackroomsLevel.LEVEL_1.height()).walls(0.16, 0.9).posts()
                .blocks(P.WAREHOUSE_FLOOR, P.CONCRETE, P.INDUSTRIAL, P.CONCRETE).lights(P.LIGHT, 0.45, 8, 0.1).specials(1 / 300.0, 1 / 250.0);
        static final Style L2 = new Style(300, 5, BackroomsLevel.LEVEL_2.height()).walls(0.62, 0.3).posts()
                .blocks(P.DARK_CONCRETE, P.CONCRETE, P.INDUSTRIAL, P.CONCRETE).lights(P.LIGHT, 0.3, 5, 0.2).specials(1 / 2500.0, 1 / 2000.0);
        static final Style L3 = new Style(400, 7, BackroomsLevel.LEVEL_3.height()).walls(0.5, 0.5)
                .blocks(P.DARK_CONCRETE, P.INDUSTRIAL, P.DARK_CONCRETE, P.CONCRETE).lights(P.LIGHT, 0.55, 7, 0.85).specials(1 / 2000.0, 1 / 1600.0);
        static final Style L4 = new Style(500, 12, BackroomsLevel.LEVEL_4.height()).walls(0.28, 0.7)
                .blocks(P.OFFICE_CARPET, P.OFFICE_WALL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.7, 4, 0.05).specials(1 / 1200.0, 1 / 1000.0);
        static final Style L6 = new Style(600, 6, BackroomsLevel.LEVEL_6.height()).walls(0.55, 0.4)
                .blocks(P.DARK_CONCRETE, P.DARK_CONCRETE, P.DARK_CONCRETE, P.DARK_CONCRETE).lights(P.LIGHT, 0.04, 6, 0.5).specials(1 / 2600.0, 1 / 2200.0);
        static final Style L7 = new Style(700, 6, BackroomsLevel.LEVEL_7.height()).walls(0.58, 0.35)
                .blocks(P.BLACK, P.BLACK, P.BLACK, P.DARK_CONCRETE).lights(P.LIGHT, 0.012, 6, 0.8).specials(1 / 3000.0, 1 / 2600.0);
        static final Style L8 = new Style(800, 4, BackroomsLevel.LEVEL_8.height()).walls(0.5, 0.5)
                .blocks(Blocks.COBBLED_DEEPSLATE.defaultBlockState(), Blocks.TUFF.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState(), Blocks.DEEPSLATE.defaultBlockState())
                .lights(P.EMERGENCY, 0.03, 4, 0.3).specials(1 / 3000.0, 1 / 2600.0);
        static final Style L9 = new Style(900, 8, BackroomsLevel.LEVEL_9.height()).walls(0.5, 0.4)
                .blocks(P.WET_CARPET, P.DARK_CONCRETE, P.DARK_CONCRETE, P.DARK_CONCRETE).lights(P.LIGHT, 0, 4, 0).specials(1 / 3500.0, 1 / 3000.0);
        static final Style L11 = new Style(1100, 20, BackroomsLevel.LEVEL_11.height()).walls(0.35, 0.8).posts()
                .blocks(P.OFFICE_CARPET, P.OFFICE_WALL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.9, 10, 0.05).specials(1 / 400.0, 1 / 350.0);
        static final Style L37 = new Style(3700, 10, BackroomsLevel.LEVEL_37.height()).walls(0.3, 0.85)
                .blocks(P.CERAMIC, P.CERAMIC, P.CERAMIC, P.CONCRETE).lights(P.LIGHT, 0.85, 5, 0).specials(1 / 900.0, 1 / 800.0);
        static final Style L324 = new Style(32400, 64, BackroomsLevel.LEVEL_324.height()).walls(0.12, 0.95).posts()
                .blocks(P.CERAMIC, P.CERAMIC, P.CERAMIC, P.CONCRETE).lights(P.LIGHT, 0.95, 16, 0).specials(1 / 120.0, 1 / 100.0);
        static final Style L999 = new Style(99900, 12, BackroomsLevel.LEVEL_999.height()).walls(0.5, 0.6)
                .blocks(P.INDUSTRIAL, P.DARK_CONCRETE, P.DARK_CONCRETE, P.DARK_CONCRETE).lights(P.LIGHT, 0.05, 6, 0.6).specials(1 / 1500.0, 1 / 1200.0);
        static final Style L3999 = new Style(39990, 8, BackroomsLevel.LEVEL_3999.height()).walls(0.48, 0.45)
                .blocks(P.WET_CARPET, P.WALLPAPER, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.8, 4, 0).specials(1 / 1400.0, 0);
    }

    static final class Style {
        final int salt, cell, h;
        double wallP = 0.5, doorP = 0.5, lightChance, flicker, exitChance, hubChance;
        int lightSpacing = 4;
        boolean posts;
        BlockState floor, wall, ceiling, filler, light;

        Style(int salt, int cell, int h) { this.salt = salt; this.cell = cell; this.h = h; }
        Style walls(double wallP, double doorP) { this.wallP = wallP; this.doorP = doorP; return this; }
        Style posts() { this.posts = true; return this; }
        Style blocks(BlockState floor, BlockState wall, BlockState ceiling, BlockState filler) {
            this.floor = floor; this.wall = wall; this.ceiling = ceiling; this.filler = filler; return this;
        }
        Style lights(BlockState light, double chance, int spacing, double flicker) {
            this.light = light; this.lightChance = chance; this.lightSpacing = spacing; this.flicker = flicker; return this;
        }
        Style specials(double exit, double hub) { this.exitChance = exit; this.hubChance = hub; return this; }
    }

    static final class Cell {
        int cx, cz, ox, oz, kind;
        boolean wall, westWall, northWall;
    }

    static final class G {
        private final ChunkAccess chunk;
        private final long seed;
        private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        private final Cell cell = new Cell();

        G(ChunkAccess chunk, long seed) {
            this.chunk = chunk;
            this.seed = seed;
        }

        void set(int wx, int y, int wz, BlockState s) {
            m.set(wx, y, wz);
            chunk.setBlockState(m, s, false);
        }

        void fill(int wx, int wz, int y0, int y1, BlockState s) {
            for (int y = y0; y <= y1; y++) set(wx, y, wz, s);
        }

        void shell(int wx, int wz, int h, BlockState floor, BlockState filler, BlockState ceiling) {
            set(wx, 0, wz, P.SUBSTRATE);
            fill(wx, wz, 1, FLOOR - 1, filler);
            set(wx, FLOOR, wz, floor);
            set(wx, FLOOR + h + 1, wz, ceiling);
            fill(wx, wz, FLOOR + h + 2, FLOOR + h + 4, filler);
            set(wx, FLOOR + h + 5, wz, P.SUBSTRATE);
        }

        void column(int wx, int wz, int h, BlockState s) {
            fill(wx, wz, FLOOR + 1, FLOOR + h, s);
        }

        void door(int wx, int wz, BlockState base, Direction facing) {
            BlockState lower = base.setValue(HorizontalDirectionalBlock.FACING, facing).setValue(DecorDoorBlock.HALF, DoubleBlockHalf.LOWER);
            set(wx, FLOOR + 1, wz, lower);
            set(wx, FLOOR + 2, wz, lower.setValue(DecorDoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        BlockState light(BlockState light, boolean flicker) {
            return light.setValue(FluorescentLightBlock.FLICKER, flicker);
        }

        long h(long a, long b, long salt) {
            long x = seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
            x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L;
            x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL;
            return x ^ (x >>> 31);
        }

        double r(long a, long b, long salt) {
            return (h(a, b, salt) >>> 11) * 0x1.0p-53;
        }

        int kind(Style s, int cx, int cz) {
            double v = r(cx, cz, s.salt + 7);
            if (v < s.exitChance) return 1;
            if (v < s.exitChance + s.hubChance) return 2;
            return 0;
        }

        boolean westWall(Style s, int cx, int cz) {
            return kind(s, cx, cz) != 0 || kind(s, cx - 1, cz) != 0 || r(cx, cz, s.salt + 1) < s.wallP;
        }

        boolean northWall(Style s, int cx, int cz) {
            return kind(s, cx, cz) != 0 || kind(s, cx, cz - 1) != 0 || r(cx, cz, s.salt + 2) < s.wallP;
        }

        boolean westDoor(Style s, int cx, int cz) {
            return kind(s, cx, cz) != 0 || kind(s, cx - 1, cz) != 0 || r(cx, cz, s.salt + 3) < s.doorP;
        }

        boolean northDoor(Style s, int cx, int cz) {
            if (kind(s, cx, cz) != 0) return false; // the special door lives in this wall
            return kind(s, cx, cz - 1) != 0 || r(cx, cz, s.salt + 4) < s.doorP;
        }

        boolean gap(Style s, int o) {
            int w = Math.max(2, s.cell / 4);
            int start = s.cell / 2 - w / 2;
            return o >= start && o < start + w;
        }

        Cell maze(Style s, int wx, int wz) {
            Cell c = cell;
            c.cx = Math.floorDiv(wx, s.cell);
            c.cz = Math.floorDiv(wz, s.cell);
            c.ox = Math.floorMod(wx, s.cell);
            c.oz = Math.floorMod(wz, s.cell);
            c.kind = kind(s, c.cx, c.cz);
            c.westWall = westWall(s, c.cx, c.cz);
            c.northWall = northWall(s, c.cx, c.cz);
            if (c.ox == 0 && c.oz == 0) {
                c.wall = s.posts || c.westWall || c.northWall || westWall(s, c.cx, c.cz - 1) || northWall(s, c.cx - 1, c.cz);
            } else if (c.ox == 0) {
                c.wall = c.westWall && !(westDoor(s, c.cx, c.cz) && gap(s, c.oz));
            } else if (c.oz == 0) {
                c.wall = c.northWall && !(northDoor(s, c.cx, c.cz) && gap(s, c.ox));
            } else {
                c.wall = false;
            }

            shell(wx, wz, s.h, s.floor, s.filler, s.ceiling);
            if (c.wall) {
                column(wx, wz, s.h, s.wall);
            } else {
                int half = s.lightSpacing / 2;
                boolean lightSpot = c.ox % s.lightSpacing == half && c.oz % s.lightSpacing == half;
                if (lightSpot && r(c.cx, c.cz, s.salt + 5) < s.lightChance) {
                    set(wx, FLOOR + s.h + 1, wz, light(s.light, r(wx, wz, s.salt + 6) < s.flicker));
                }
            }
            if (c.kind != 0) {
                int mid = s.cell / 2;
                if (c.oz == 0 && c.ox == mid) {
                    door(wx, wz, c.kind == 1 ? P.EXIT : P.HUB_DOOR, Direction.SOUTH);
                } else if (!c.wall && c.ox == mid && c.oz == mid) {
                    set(wx, FLOOR + s.h + 1, wz, light(P.LIGHT, false));
                }
            }
            return c;
        }
    }
}
