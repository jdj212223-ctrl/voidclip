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

    /** Where along Z an arrival should aim, so the teleporter's 24-block search can't miss the level's only open space. */
    public static int landingZ(BackroomsLevel level, int z) {
        // Level !: one 5-wide corridor every 64 blocks of solid concrete. Land in it, not in the wall.
        return level == BackroomsLevel.LEVEL_END ? Math.floorDiv(z, 64) * 64 + 3 : z;
    }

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
            case LEVEL_0_2 -> renewed(g, wx, wz);
            case LEVEL_13 -> apartments(g, wx, wz);
            case LEVEL_14 -> hospital(g, wx, wz);
            case LEVEL_18 -> nursery(g, wx, wz);
            case LEVEL_19 -> attic(g, wx, wz);
            case LEVEL_20 -> parking(g, wx, wz);
            case LEVEL_21 -> terminal(g, wx, wz);
            case LEVEL_52 -> school(g, wx, wz);
            case LEVEL_64 -> mall(g, wx, wz);
            case LEVEL_283 -> waitingRooms(g, wx, wz);
            case LEVEL_FUN -> party(g, wx, wz);
            case LEVEL_BRICK -> brick(g, wx, wz);
            case LEVEL_15 -> laundromat(g, wx, wz);
            case LEVEL_22 -> stairwells(g, wx, wz);
            case LEVEL_26 -> drowned(g, wx, wz);
            case LEVEL_33 -> servers(g, wx, wz);
            case LEVEL_40 -> theatre(g, wx, wz);
            case LEVEL_55 -> tunnels(g, wx, wz);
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
            // Nineteen doors on the north wall, the rest facing them from the south. None of them are labelled.
            if ((oz == 0 || oz == 39) && ox >= 2 && ox <= 38 && (ox - 2) % 2 == 0) {
                int i = (ox - 2) / 2 + (oz == 39 ? 19 : 0);
                if (i < BackroomsLevel.HUB_DOORS.size()) {
                    BlockState door = P.HUB_DOOR.setValue(HubDoorBlock.LEVEL, BackroomsLevel.HUB_DOORS.get(i).ordinal());
                    g.door(wx, wz, door, oz == 0 ? Direction.SOUTH : Direction.NORTH);
                }
            }
            return;
        }
        if (!wall && ox % 5 == 2 && oz % 5 == 2) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, false));
    }

    // ---------------------------------------------------------------- level 0.2: renewed torment

    private static void renewed(G g, int wx, int wz) {
        Cell c = g.maze(S.L02, wx, wz);
        int h = S.L02.h;
        if (c.wall) {
            // Strips of the old yellow left between the stains.
            if (g.r(wx, wz, 2001) < 0.35) g.column(wx, wz, h, P.WALLPAPER);
            return;
        }
        // Tiles missing from the ceiling. Nothing up there but more dark.
        if (g.r(wx, wz, 2002) < 0.04) g.set(wx, FLOOR + h + 1, wz, Blocks.AIR.defaultBlockState());
    }

    // ---------------------------------------------------------------- level 13: the infinite apartments

    private static void apartments(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_13.height();
        int oz = Math.floorMod(wz, 26), ox = Math.floorMod(wx, 8);
        int row = Math.floorDiv(wz, 26), unit = Math.floorDiv(wx, 8);
        boolean cross = Math.floorMod(wx, 160) <= 2; // a stairwell-wide cut every so often, so the rows connect
        boolean corridor = (oz >= 12 && oz <= 14) || (cross && oz != 0);
        g.shell(wx, wz, h, P.APARTMENT_CARPET, P.CONCRETE, P.CEILING);
        if (corridor) {
            if (oz == 13 && Math.floorMod(wx, 6) == 3) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 1301) < 0.15));
            return;
        }
        boolean front = oz == 11 || oz == 15;
        if (oz == 0 || front || ox == 0) {
            g.column(wx, wz, h, P.APARTMENT_WALLPAPER);
            if (front && ox == 4) {
                Direction facing = oz == 11 ? Direction.SOUTH : Direction.NORTH;
                int side = oz == 11 ? 0 : 1;
                double v = g.r(unit, row * 2 + side, 1302);
                if (v < 0.22) {
                    // Someone left this one open. It is the same apartment as all the others.
                    g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.AIR.defaultBlockState());
                } else {
                    g.door(wx, wz, v < 0.22 + 1 / 400.0 ? P.EXIT : v < 0.22 + 1 / 400.0 + 1 / 350.0 ? P.HUB_DOOR : P.HOTEL_DOOR, facing);
                }
            }
            if (oz == 0 && ox >= 3 && ox <= 5) g.fill(wx, wz, FLOOR + 2, FLOOR + 3, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
            return;
        }
        // Inside a unit: a counter, a dead television, one light that mostly doesn't work.
        int depth = oz < 11 ? 11 - oz : oz - 15; // 1 at the door, 10 at the back
        int side = oz < 11 ? 0 : 1;
        if (depth == 9 && ox >= 1 && ox <= 3) {
            g.set(wx, FLOOR + 1, wz, Blocks.SMOOTH_QUARTZ.defaultBlockState());
            if (ox == 2) g.set(wx, FLOOR + 2, wz, Blocks.IRON_TRAPDOOR.defaultBlockState()); // the sink
        } else if (depth == 6 && ox == 6) {
            g.set(wx, FLOOR + 1, wz, P.COMPUTER.setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
        } else if (depth == 5 && ox == 4 && g.r(unit, row * 2 + side, 1303) < 0.3) {
            g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, true));
        }
    }

    // ---------------------------------------------------------------- level 14: the ward

    private static void hospital(G g, int wx, int wz) {
        Cell c = g.maze(S.L14, wx, wz);
        if (c.wall || c.kind != 0) return;
        double kind = g.r(c.cx, c.cz, 1401);
        int ox = c.ox, oz = c.oz;
        if (kind < 0.45) {
            // Gurneys, made up, empty. A curtain rail between them.
            if ((oz == 3 || oz == 7) && ox >= 2 && ox <= 4) {
                g.set(wx, FLOOR + 1, wz, Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState());
                g.set(wx, FLOOR + 2, wz, Blocks.WHITE_CARPET.defaultBlockState());
            } else if (oz == 5 && ox >= 1 && ox <= 5) {
                g.fill(wx, wz, FLOOR + 1, FLOOR + 3, Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState());
            }
        } else if (kind < 0.6 && ox == 7 && oz >= 2 && oz <= 8 && oz % 3 == 2) {
            g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.IRON_BARS.defaultBlockState()); // drip stands
        }
    }

    // ---------------------------------------------------------------- level 18: childhood memories

    private static void nursery(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_18.height();
        int t = 40;
        int ox = Math.floorMod(wx, t), oz = Math.floorMod(wz, t);
        int tx = Math.floorDiv(wx, t), tz = Math.floorDiv(wz, t);
        g.shell(wx, wz, h, P.PLAYROOM_CARPET, P.CONCRETE, P.CEILING);
        boolean wallX = ox <= 1, wallZ = oz <= 1;
        boolean doorX = oz >= 16 && oz <= 23, doorZ = ox >= 16 && ox <= 23;
        if ((wallX && !doorX) || (wallZ && !doorZ)) {
            g.column(wx, wz, h, P.NURSERY_WALLPAPER);
            // A normal door. At the bottom of a wall built for something much bigger than you.
            if (oz == 1 && ox == 30) {
                double v = g.r(tx, tz, 1801);
                g.door(wx, wz, v < 1 / 25.0 ? P.EXIT : v < 1 / 25.0 + 1 / 20.0 ? P.HUB_DOOR : P.HOTEL_DOOR, Direction.SOUTH);
            }
            if (oz == 1 && ox == 8) g.set(wx, FLOOR + 1, wz, P.NURSERY_WALLPAPER);
            return;
        }
        if ((wallX && doorX) || (wallZ && doorZ)) {
            // Doorways the height of the room.
            return;
        }
        if (oz == 2 && ox == 8) g.set(wx, FLOOR + 1, wz, P.OUTLET.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        double kind = g.r(tx, tz, 1802);
        if (kind < 0.45) {
            // The table. You fit underneath it standing up.
            boolean leg = (ox == 8 || ox == 9 || ox == 30 || ox == 31) && (oz == 10 || oz == 11 || oz == 28 || oz == 29);
            if (leg) g.fill(wx, wz, FLOOR + 1, FLOOR + 6, Blocks.OAK_LOG.defaultBlockState());
            if (ox >= 7 && ox <= 32 && oz >= 9 && oz <= 30) g.set(wx, FLOOR + 7, wz, Blocks.OAK_PLANKS.defaultBlockState());
        } else if (kind < 0.8) {
            // Building blocks, each taller than you, left where they fell.
            int[][] blocks = {{6, 6}, {26, 8}, {12, 26}, {28, 28}};
            BlockState[] colours = {Blocks.RED_CONCRETE.defaultBlockState(), Blocks.BLUE_CONCRETE.defaultBlockState(),
                    Blocks.YELLOW_CONCRETE.defaultBlockState(), Blocks.GREEN_CONCRETE.defaultBlockState()};
            for (int i = 0; i < blocks.length; i++) {
                if (g.r(tx * 4 + i, tz, 1803) < 0.4) continue;
                int bx = blocks[i][0], bz = blocks[i][1];
                if (ox >= bx && ox < bx + 4 && oz >= bz && oz < bz + 4) {
                    g.fill(wx, wz, FLOOR + 1, FLOOR + 4, colours[(i + tx + tz) & 3]);
                    // Stacked on the last one, sometimes.
                    if (i == 3 && g.r(tx, tz, 1804) < 0.5 && ox >= bx + 1 && ox < bx + 3 && oz >= bz + 1 && oz < bz + 3) {
                        g.fill(wx, wz, FLOOR + 5, FLOOR + 6, colours[(i + tx + tz + 1) & 3]);
                    }
                }
            }
        }
        // One nightlight per room. It is very far up.
        if (ox == 20 && oz == 20 && g.r(tx, tz, 1805) < 0.7) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(tx, tz, 1806) < 0.4));
    }

    // ---------------------------------------------------------------- level 19: the attic

    private static void attic(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_19.height();
        int oz = Math.floorMod(wz, 20), ox = Math.floorMod(wx, 12);
        int tx = Math.floorDiv(wx, 12), tz = Math.floorDiv(wz, 20);
        int d = Math.abs(oz - 10);
        int roof = Math.max(2, h - d / 2); // a gable, again and again
        g.shell(wx, wz, h, Blocks.SPRUCE_PLANKS.defaultBlockState(), P.CONCRETE, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        if (roof < h) g.fill(wx, wz, FLOOR + roof + 1, FLOOR + h, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        if (Math.floorMod(wx, 4) == 0) g.set(wx, FLOOR, wz, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()); // joists
        if (ox == 0 && roof >= 6) g.set(wx, FLOOR + 5, wz, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        if (d >= 8 && g.r(wx, wz, 1901) < 0.06) g.set(wx, FLOOR + roof, wz, Blocks.COBWEB.defaultBlockState());
        double boxes = g.r(tx, tz, 1902);
        if (boxes < 0.55 && ox >= 3 && ox <= 7 && d >= 4 && d <= 7) {
            int stack = 1 + (int) (g.r(wx, wz, 1903) * Math.min(3, roof - 1));
            if (g.r(wx, wz, 1904) < 0.7) g.fill(wx, wz, FLOOR + 1, FLOOR + stack, P.BOX);
        } else if (boxes > 0.85 && ox == 6 && oz == 13) {
            g.set(wx, FLOOR + 1, wz, Blocks.CHEST.defaultBlockState()); // empty. you checked.
        }
        if (ox == 6 && oz == 10 && g.r(tx, tz, 1905) < 0.25) {
            g.set(wx, FLOOR + roof, wz, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
        if (oz == 10 && ox == 9) {
            double v = g.r(tx, tz, 1906);
            if (v < 1 / 300.0) g.set(wx, FLOOR, wz, Blocks.SPRUCE_TRAPDOOR.defaultBlockState()); // a hatch. Nothing under it but floor.
        }
    }

    // ---------------------------------------------------------------- level 20: the parking garage

    private static void parking(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_20.height();
        int ox = Math.floorMod(wx, 12), oz = Math.floorMod(wz, 16);
        int tx = Math.floorDiv(wx, 12), tz = Math.floorDiv(wz, 16);
        boolean stall = (oz >= 2 && oz <= 6) || (oz >= 10 && oz <= 14);
        BlockState floor = stall && ox % 3 == 0 ? P.PARKING_LINE : P.CONCRETE;
        g.shell(wx, wz, h, floor, P.CONCRETE, P.CONCRETE);
        if (ox <= 1 && oz <= 1) {
            g.column(wx, wz, h, P.CONCRETE);
            if (ox == 0 && oz == 1) {
                double v = g.r(tx, tz, 2001);
                if (v < 1 / 500.0) g.door(wx, wz, P.EXIT, Direction.SOUTH);
                else if (v < 1 / 500.0 + 1 / 400.0) g.door(wx, wz, P.HUB_DOOR, Direction.SOUTH);
            }
            if (ox == 1 && oz == 1 && g.r(tx, tz, 2002) < 0.3) g.set(wx, FLOOR + 3, wz, P.CONCRETE); // a sign that says nothing
            return;
        }
        if ((oz == 2 || oz == 14) && ox % 3 == 1) g.set(wx, FLOOR + 1, wz, Blocks.SMOOTH_STONE_SLAB.defaultBlockState()); // wheel stops
        if (oz == 8 && ox == 6 && g.r(tx, tz, 2003) < 0.45) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(tx, tz, 2004) < 0.2));
    }

    // ---------------------------------------------------------------- level 21: the terminal

    private static void terminal(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_21.height();
        int ox = Math.floorMod(wx, 64), oz = Math.floorMod(wz, 48);
        int tx = Math.floorDiv(wx, 64), tz = Math.floorDiv(wz, 48);
        g.shell(wx, wz, h, P.TERMINAL_CARPET, P.CONCRETE, P.CEILING);
        if (oz >= 43) {
            g.column(wx, wz, h, P.CONCRETE);
            if (oz == 43 && ox == 31) {
                double v = g.r(tx, tz, 2101);
                g.door(wx, wz, v < 1 / 60.0 ? P.EXIT : v < 1 / 60.0 + 1 / 50.0 ? P.HUB_DOOR : P.HOTEL_DOOR, Direction.NORTH);
            }
            return;
        }
        if (oz == 42) {
            // The window. Planes would be out there. It is black all the way down.
            boolean mullion = ox % 8 == 0;
            g.column(wx, wz, h, mullion ? P.CONCRETE : Blocks.BLACK_STAINED_GLASS.defaultBlockState());
            if (ox == 31) g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.AIR.defaultBlockState());
            return;
        }
        boolean seatRow = (oz == 18 || oz == 22 || oz == 26 || oz == 30) && ((ox >= 6 && ox <= 26) || (ox >= 36 && ox <= 56));
        if (seatRow) {
            g.set(wx, FLOOR + 1, wz, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
            return;
        }
        if (oz == 36 && ox >= 28 && ox <= 34) g.set(wx, FLOOR + 1, wz, Blocks.BIRCH_PLANKS.defaultBlockState()); // the gate desk
        if (oz == 13 && (ox == 31 || ox == 32)) {
            g.fill(wx, wz, FLOOR + 1, FLOOR + 3, P.CONCRETE);
            g.set(wx, FLOOR + 4, wz, P.CONSOLE.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH)); // departures. all of them delayed.
        }
        if (ox % 8 == 4 && (oz == 4 || oz == 9 || oz == 24 || oz == 34) && g.r(wx, wz, 2102) < 0.7) {
            g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 2103) < 0.05));
        }
    }

    // ---------------------------------------------------------------- level 52: school halls

    private static void school(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_52.height();
        int ox = Math.floorMod(wx, 20), oz = Math.floorMod(wz, 30);
        int tx = Math.floorDiv(wx, 20), tz = Math.floorDiv(wz, 30);
        boolean cross = Math.floorMod(wx, 80) <= 4;
        boolean hall = oz <= 4 || cross;
        g.shell(wx, wz, h, P.LINOLEUM, P.CONCRETE, P.CEILING);
        if (hall) {
            if ((oz == 2 && Math.floorMod(wx, 5) == 2) || (cross && Math.floorMod(wx, 80) == 2 && Math.floorMod(wz, 5) == 2)) {
                g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 5201) < 0.1));
            }
            return;
        }
        if (oz == 5 || oz == 29) {
            // Lockers line the hall. One of them is always slightly open. None of them are.
            Direction facing = oz == 5 ? Direction.NORTH : Direction.SOUTH;
            g.column(wx, wz, h, P.OFFICE_WALL);
            if (ox == 10 && oz == 5) {
                double v = g.r(tx, tz, 5202);
                if (v < 0.4) g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.AIR.defaultBlockState());
                else g.door(wx, wz, v < 0.4 + 1 / 200.0 ? P.EXIT : v < 0.4 + 1 / 200.0 + 1 / 160.0 ? P.HUB_DOOR : P.HOTEL_DOOR, facing);
            } else if (ox != 0) {
                g.fill(wx, wz, FLOOR + 1, FLOOR + 2, P.LOCKER.setValue(HorizontalDirectionalBlock.FACING, facing));
            }
            return;
        }
        if (oz == 6 || ox == 0) {
            g.column(wx, wz, h, P.OFFICE_WALL);
            if (oz == 6 && ox == 10 && g.r(tx, tz, 5202) < 0.4) g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.AIR.defaultBlockState());
            return;
        }
        // A classroom. The chalkboard was wiped. Not very well.
        if (oz == 7 && ox >= 6 && ox <= 14) {
            g.fill(wx, wz, FLOOR + 2, FLOOR + 3, P.CHALKBOARD.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        }
        boolean deskRow = oz >= 12 && oz <= 26 && (oz - 12) % 3 == 0;
        if (deskRow && ox >= 3 && ox <= 17 && ox % 3 == 0) {
            g.set(wx, FLOOR + 1, wz, Blocks.BIRCH_SLAB.defaultBlockState());
        } else if (deskRow && ox >= 3 && ox <= 17 && ox % 3 == 1 && g.r(wx, wz, 5203) < 0.85) {
            g.set(wx, FLOOR + 1, wz, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
        }
        if (ox % 5 == 2 && oz % 5 == 2 && g.r(tx, tz, 5204) < 0.5) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 5205) < 0.2));
    }

    // ---------------------------------------------------------------- level 64: the dead mall

    private static void mall(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_64.height();
        int ox = Math.floorMod(wx, 12), oz = Math.floorMod(wz, 64);
        int tx = Math.floorDiv(wx, 12), tz = Math.floorDiv(wz, 64);
        boolean cross = Math.floorMod(wx, 96) <= 5;
        boolean concourse = oz <= 19 || cross;
        boolean skylight = oz >= 6 && oz <= 13 && !cross;
        g.shell(wx, wz, h, P.MALL_TILE, P.CONCRETE, skylight ? Blocks.BLACK_STAINED_GLASS.defaultBlockState() : P.CEILING);
        if (concourse) {
            int px = Math.floorMod(wx, 24);
            if ((px == 12 || px == 13) && (oz == 9 || oz == 10) && !cross) {
                g.set(wx, FLOOR + 1, wz, Blocks.PODZOL.defaultBlockState());
                if (px == 12 && oz == 9) g.set(wx, FLOOR + 2, wz, Blocks.DEAD_BUSH.defaultBlockState());
                return;
            }
            if ((px == 11 || px == 14) && (oz >= 8 && oz <= 11) || (oz == 8 || oz == 11) && px >= 11 && px <= 14) {
                if (!cross) g.set(wx, FLOOR + 1, wz, Blocks.POLISHED_ANDESITE.defaultBlockState());
                return;
            }
            if (Math.floorMod(wx, 8) == 4 && (oz == 3 || oz == 16) && g.r(wx, wz, 6401) < 0.6) {
                g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, g.r(wx, wz, 6402) < 0.1));
            }
            return;
        }
        boolean front = oz == 20 || oz == 63;
        if (oz == 42 || ox == 0) {
            g.column(wx, wz, h, P.CONCRETE);
            return;
        }
        if (front) {
            double store = g.r(tx, tz * 2 + (oz == 20 ? 0 : 1), 6403);
            boolean entrance = ox >= 5 && ox <= 7;
            for (int y = FLOOR + 1; y <= FLOOR + h; y++) {
                BlockState st;
                if (y > FLOOR + 6) st = P.CONCRETE;
                else if (entrance && store < 0.5) st = Blocks.AIR.defaultBlockState(); // open, and empty
                else if (entrance && store < 0.8) st = Blocks.IRON_BARS.defaultBlockState(); // shutter down
                else st = Blocks.BLACK_STAINED_GLASS.defaultBlockState();
                g.set(wx, y, wz, st);
            }
            if (entrance && ox == 6 && store >= 0.8 && store < 0.8 + 1 / 30.0) {
                g.door(wx, wz, P.EXIT, oz == 20 ? Direction.NORTH : Direction.SOUTH);
            } else if (entrance && ox == 6 && store >= 0.8 + 1 / 30.0 && store < 0.8 + 1 / 30.0 + 1 / 25.0) {
                g.door(wx, wz, P.HUB_DOOR, oz == 20 ? Direction.NORTH : Direction.SOUTH);
            }
            return;
        }
        // Inside a store: racks with nothing on them.
        g.set(wx, FLOOR, wz, P.LINOLEUM);
        int depth = oz < 42 ? oz - 20 : 63 - oz;
        if (depth % 5 == 0 && ox >= 2 && ox <= 10 && depth >= 5 && depth <= 15) g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.IRON_BARS.defaultBlockState());
        if (ox == 6 && depth == 10 && g.r(tx, tz * 2 + (oz < 42 ? 0 : 1), 6404) < 0.2) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, true));
    }

    // ---------------------------------------------------------------- level 283: the last room

    private static void waitingRooms(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_283.height();
        int ox = Math.floorMod(wx, 14), oz = Math.floorMod(wz, 14);
        int tx = Math.floorDiv(wx, 14), tz = Math.floorDiv(wz, 14);
        g.shell(wx, wz, h, P.OFFICE_CARPET, P.CONCRETE, P.CEILING);
        boolean gapX = oz == 6 || oz == 7, gapZ = ox == 6 || ox == 7;
        if ((ox == 0 && !gapX) || (oz == 0 && !gapZ)) {
            g.column(wx, wz, h, P.WAITING_WALL);
            if (oz == 0 && ox == 11) {
                // The door they are all waiting for.
                double v = g.r(tx, tz, 28301);
                g.door(wx, wz, v < 1 / 500.0 ? P.EXIT : v < 1 / 500.0 + 1 / 400.0 ? P.HUB_DOOR : P.HOTEL_DOOR, Direction.SOUTH);
            }
            if (oz == 0 && ox == 3) g.set(wx, FLOOR + 3, wz, P.CONSOLE.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)); // now serving
            return;
        }
        if ((oz == 5 || oz == 8 || oz == 11) && ox >= 2 && ox <= 12 && !gapZ) {
            g.set(wx, FLOOR + 1, wz, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
            return;
        }
        if ((ox == 3 || ox == 10) && oz == 9) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, false));
    }

    // ---------------------------------------------------------------- level fun

    private static void party(G g, int wx, int wz) {
        Style s = S.FUN;
        Cell c = g.maze(s, wx, wz);
        int m = s.cell / 2, h = s.h;
        if (c.wall) {
            // The only way out: a door in the wallpaper, in the wallpaper. You find it with your hand, not your eyes.
            if (c.ox == 0 && c.oz == 3 && c.westWall && g.r(c.cx, c.cz, 7001) < 1 / 120.0) g.door(wx, wz, P.PARTY_EXIT, Direction.EAST);
            return;
        }
        double kind = g.r(c.cx, c.cz, 7002);
        if (kind < 0.5 && c.oz == m && (c.ox == m - 1 || c.ox == m)) {
            // Someone's cake. The candle was never lit.
            g.set(wx, FLOOR + 1, wz, Blocks.WHITE_CONCRETE.defaultBlockState());
            if (c.ox == m) g.set(wx, FLOOR + 2, wz, P.PARTY_CAKE); // do not eat the cake
            return;
        }
        boolean corner = (c.ox == 1 || c.ox == s.cell - 1) && (c.oz == 1 || c.oz == s.cell - 1);
        if (corner && kind > 0.2) {
            double v = g.r(wx, wz, 7003);
            g.set(wx, FLOOR + h, wz, v < 0.33 ? P.BALLOON_RED : v < 0.66 ? P.BALLOON_YELLOW : P.BALLOON_BLUE);
        } else if (c.oz == m && kind >= 0.5 && c.ox >= 1) {
            g.set(wx, FLOOR + h, wz, P.STREAMER.setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }
        if (c.ox == 1 && c.oz != 0 && c.westWall && !(g.westDoor(s, c.cx, c.cz) && g.gap(s, c.oz)) && g.r(wx, wz, 7004) < 0.12) {
            g.set(wx, FLOOR + 2, wz, P.SMILEY.setValue(HorizontalDirectionalBlock.FACING, Direction.EAST)); // =)
        }
    }

    // ---------------------------------------------------------------- level brick

    private static void brick(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_BRICK.height();
        int t = 96;
        int ox = Math.floorMod(wx, t), oz = Math.floorMod(wz, t);
        int tx = Math.floorDiv(wx, t), tz = Math.floorDiv(wz, t);
        g.shell(wx, wz, h, P.BASEPLATE, P.CONCRETE, P.SKY);
        floatingPart(g, wx, wz);
        double kind = g.r(tx, tz, 8001);
        if (kind < 0.35) return; // nothing. As far as you can see.
        if (kind < 0.55) {
            // Spawn pads, in a row, for players who aren't coming.
            if (oz >= 44 && oz <= 49 && ox >= 20 && ox <= 75 && Math.floorMod(ox - 20, 12) <= 5) g.set(wx, FLOOR + 1, wz, P.SPAWN_PAD);
            // A door standing on its own in a frame, as if someone placed it and logged off.
            if (oz == 60 && ox >= 47 && ox <= 49 && g.r(tx, tz, 8002) < 0.45) {
                if (ox == 48) g.door(wx, wz, g.r(tx, tz, 8002) < 0.3 ? P.EXIT : P.HUB_DOOR, Direction.SOUTH);
                else g.fill(wx, wz, FLOOR + 1, FLOOR + 2, P.PLASTIC_GREY);
                g.set(wx, FLOOR + 3, wz, P.PLASTIC_GREY);
            }
        } else if (kind < 0.7) {
            obby(g, wx, wz, ox, oz);
        } else if (kind < 0.86) {
            freeModelHouse(g, wx, wz, ox, oz, tx, tz);
        } else {
            // Someone started building here.
            int bx = Math.floorDiv(ox, 6), bz = Math.floorDiv(oz, 6);
            double v = g.r(tx * 16 + bx, tz * 16 + bz, 8003);
            if (v < 0.18 && Math.floorMod(ox, 6) < 4 && Math.floorMod(oz, 6) < 2) {
                int hgt = 1 + (int) (g.r(tx * 16 + bx, tz * 16 + bz, 8004) * 4);
                g.fill(wx, wz, FLOOR + 1, FLOOR + hgt, plastic(v * 5.5));
            }
        }
    }

    // ---------------------------------------------------------------- 2.4: level 15, the laundromat

    private static void laundromat(G g, int wx, int wz) {
        Cell c = g.maze(S.L15, wx, wz);
        if (c.wall || c.kind != 0) return;
        int ox = c.ox, oz = c.oz;
        // Two rows of machines back to back, a stacked pair in each spot, a gap halfway down to get round them.
        boolean row = (ox == 7 || ox == 8 || ox == 16 || ox == 17) && oz >= 3 && oz <= 20 && (oz < 11 || oz > 13);
        if (row) {
            Direction facing = ox == 7 || ox == 16 ? Direction.WEST : Direction.EAST;
            BlockState m = P.WASHER.setValue(HorizontalDirectionalBlock.FACING, facing);
            g.set(wx, FLOOR + 1, wz, m);
            if (g.r(wx, wz, 1501) < 0.8) g.set(wx, FLOOR + 2, wz, m);
            return;
        }
        // Folding tables. Plastic chairs facing the machines, as if someone was waiting for a load to finish.
        if ((ox == 12) && oz >= 4 && oz <= 9) {
            g.set(wx, FLOOR + 1, wz, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        } else if ((ox == 10 || ox == 14) && oz % 4 == 1 && oz >= 5 && oz <= 19 && g.r(wx, wz, 1502) < 0.6) {
            g.set(wx, FLOOR + 1, wz, Blocks.WHITE_CARPET.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- level 22: the stairwells

    private static final int STAIR_TOWER = 10, STAIR_RING = 32;

    /** Index of a tower cell along the stairs going up, or -1 if it's not on the ring. */
    private static int stairIndex(int ox, int oz) {
        if (oz == 1 && ox >= 1 && ox <= 9) return ox - 1;
        if (ox == 9 && oz >= 2 && oz <= 9) return 8 + (oz - 1);
        if (oz == 9 && ox >= 1 && ox <= 8) return 16 + (9 - ox);
        if (ox == 1 && oz >= 2 && oz <= 8) return 24 + (9 - oz);
        return -1;
    }

    private static Direction stairFacing(int i) {
        return i < 8 ? Direction.EAST : i < 16 ? Direction.SOUTH : i < 24 ? Direction.WEST : Direction.NORTH;
    }

    private static void stairwells(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_22.height();
        int ox = Math.floorMod(wx, STAIR_TOWER), oz = Math.floorMod(wz, STAIR_TOWER);
        int tx = Math.floorDiv(wx, STAIR_TOWER), tz = Math.floorDiv(wz, STAIR_TOWER);
        g.shell(wx, wz, h, P.CONCRETE, P.CONCRETE, P.CONCRETE);
        if (ox == 0 || oz == 0) {
            if (ox == 0 && oz == 0) {
                g.column(wx, wz, h, P.STAIRWELL_WALL);
                return;
            }
            g.column(wx, wz, h, P.STAIRWELL_WALL);
            int o = ox == 0 ? oz : ox;
            // Ground floor: a doorway through to the next stairwell, which is this one.
            if (o == 4 || o == 5) g.fill(wx, wz, FLOOR + 1, FLOOR + 3, Blocks.AIR.defaultBlockState());
            if (o == 5) {
                // A landing door on each side, at whatever height the stairs pass it. Most are painted shut.
                landingDoor(g, wx, wz, h, ox == 0 ? tx - 1 : tx, ox == 0 ? tz : tz - 1, ox == 0 ? stairIndex(9, 5) : stairIndex(5, 9),
                        ox == 0 ? Direction.WEST : Direction.NORTH);
                landingDoor(g, wx, wz, h, tx, tz, ox == 0 ? stairIndex(1, 5) : stairIndex(5, 1),
                        ox == 0 ? Direction.EAST : Direction.SOUTH);
            }
            if (o == 2 || o == 8 || o == 5 && ox == 0) {
                for (int y = FLOOR + 4; y < FLOOR + h; y += 6) g.set(wx, y, wz, g.light(P.EMERGENCY, g.r(wx, y, 2203) < 0.3));
            }
            return;
        }
        int i = stairIndex(ox, oz);
        if (i >= 0) {
            BlockState step = Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, stairFacing(i));
            for (int y = FLOOR + 1 + i; y <= FLOOR + h; y += STAIR_RING) {
                g.set(wx, y, wz, step);
                if (y - 1 > FLOOR) g.set(wx, y - 1, wz, P.CONCRETE);
            }
            return;
        }
        // The shaft. Something at the bottom, flat and black. It's water. Probably.
        g.set(wx, FLOOR + 1, wz, P.WATER);
        int ri = -1;
        if (ox == 2 && oz >= 3 && oz <= 7) ri = stairIndex(1, oz);
        else if (ox == 8 && oz >= 3 && oz <= 7) ri = stairIndex(9, oz);
        else if (oz == 2 && ox >= 3 && ox <= 7) ri = stairIndex(ox, 1);
        else if (oz == 8 && ox >= 3 && ox <= 7) ri = stairIndex(ox, 9);
        if (ri >= 0) {
            // The handrail. It's the only thing between you and the drop, and it's only waist high.
            for (int y = FLOOR + 2 + ri; y <= FLOOR + h; y += STAIR_RING) g.set(wx, y, wz, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private static void landingDoor(G g, int wx, int wz, int h, int tx, int tz, int ring, Direction facing) {
        for (int k = 0; ; k++) {
            int y = FLOOR + 2 + ring + k * STAIR_RING;
            if (y + 1 > FLOOR + h) return;
            if (y <= FLOOR + 4) continue; // the ground floor has its doorway already
            double v = g.r(tx * 31L + k, tz * 17L + ring, 2201);
            BlockState door = v < 0.05 ? P.EXIT : v < 0.07 ? P.HUB_DOOR : P.HOTEL_DOOR;
            BlockState lower = door.setValue(HorizontalDirectionalBlock.FACING, facing).setValue(DecorDoorBlock.HALF, DoubleBlockHalf.LOWER);
            g.set(wx, y, wz, lower);
            g.set(wx, y + 1, wz, lower.setValue(DecorDoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    // ---------------------------------------------------------------- level 26: the drowned offices

    private static void drowned(G g, int wx, int wz) {
        Cell c = g.maze(S.L26, wx, wz);
        if (c.wall) return;
        int ox = c.ox, oz = c.oz;
        boolean desk = c.kind == 0 && (ox == 3 || ox == 7) && (oz == 4 || oz == 8) && g.r(c.cx, c.cz, 2601) < 0.7;
        if (desk) {
            g.set(wx, FLOOR + 1, wz, Blocks.BIRCH_PLANKS.defaultBlockState());
            g.set(wx, FLOOR + 2, wz, P.COMPUTER.setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
        } else if (g.get(wx, FLOOR + 1, wz).isAir() && g.r(Math.floorDiv(wx, 3), Math.floorDiv(wz, 3), 2602) < 0.62) {
            // The floor went soft and sank where the water sat longest. Wade through, or go round.
            g.set(wx, FLOOR - 1, wz, P.OFFICE_CARPET);
            g.set(wx, FLOOR, wz, P.WATER);
        }
    }

    // ---------------------------------------------------------------- level 33: the server farm

    private static void servers(G g, int wx, int wz) {
        Cell c = g.maze(S.L33, wx, wz);
        if (c.wall || c.kind != 0) return;
        int ox = c.ox, oz = c.oz, n = S.L33.cell;
        if (oz >= 2 && oz <= n - 2 && oz % 3 == 0 && ox >= 2 && ox <= n - 2 && ox != n / 2 && ox != n / 2 + 1) {
            BlockState rack = P.SERVER_RACK.setValue(HorizontalDirectionalBlock.FACING, (oz / 3) % 2 == 0 ? Direction.SOUTH : Direction.NORTH);
            g.fill(wx, wz, FLOOR + 1, FLOOR + 2 + (g.r(wx, wz, 3301) < 0.7 ? 1 : 0), rack);
        } else if (oz % 3 == 1 && ox % 4 == 2 && g.r(wx, wz, 3302) < 0.5) {
            g.set(wx, FLOOR + S.L33.h, wz, P.PIPE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X)); // cable tray
        }
    }

    // ---------------------------------------------------------------- level 40: the theatre

    private static final int THEATRE_W = 40, THEATRE_D = 48;

    /** How high the raked floor is at this depth. The back rows are up near the ceiling. */
    private static int rake(int oz) {
        if (oz <= 5) return 15;
        if (oz >= 36) return 0;
        return (36 - oz) / 2;
    }

    private static void theatre(G g, int wx, int wz) {
        int h = BackroomsLevel.LEVEL_40.height();
        int ox = Math.floorMod(wx, THEATRE_W), oz = Math.floorMod(wz, THEATRE_D);
        int tx = Math.floorDiv(wx, THEATRE_W), tz = Math.floorDiv(wz, THEATRE_D);
        g.shell(wx, wz, h, P.THEATRE_CARPET, P.CONCRETE, P.DARK_CONCRETE);
        boolean side = ox == 0 || ox == THEATRE_W - 1;
        if (oz == 0 || oz == THEATRE_D - 1) {
            g.column(wx, wz, h, oz == 0 ? P.VELVET_CURTAIN : P.CONCRETE);
            return;
        }
        if (side) {
            g.column(wx, wz, h, P.VELVET_CURTAIN);
            // Side exits down at the front, onto the next screen along. One in a while it's a real exit.
            if (oz >= 41 && oz <= 42) {
                int across = ox == 0 ? tx : tx + 1;
                double v = g.r(across, tz, 4001);
                if (v < 0.08) {
                    if (oz == 41) g.door(wx, wz, v < 0.05 ? P.EXIT : P.HUB_DOOR, ox == 0 ? Direction.EAST : Direction.WEST);
                } else {
                    g.fill(wx, wz, FLOOR + 1, FLOOR + 3, Blocks.AIR.defaultBlockState());
                }
            }
            if (oz % 8 == 4) g.set(wx, FLOOR + rake(oz) + 4, wz, g.light(P.EMERGENCY, g.r(wx, wz, 4002) < 0.4));
            return;
        }
        if (oz == THEATRE_D - 2) {
            // The screen. Lit from somewhere behind you. Nothing showing on it.
            g.column(wx, wz, h, P.CONCRETE);
            if (ox >= 4 && ox <= THEATRE_W - 5) g.fill(wx, wz, FLOOR + 3, FLOOR + 14, P.SCREEN);
            return;
        }
        int r = rake(oz);
        if (r > 0) g.fill(wx, wz, FLOOR + 1, FLOOR + r, P.THEATRE_CARPET);
        boolean aisle = ox <= 3 || (ox >= 18 && ox <= 21) || ox >= THEATRE_W - 4;
        if (aisle) {
            if (oz > 5 && oz < 36 && rake(oz - 1) > r) {
                g.set(wx, FLOOR + r + 1, wz, Blocks.DARK_OAK_STAIRS.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
            }
            return;
        }
        if (oz >= 6 && oz <= 35 && oz % 2 == 0) {
            // A seat, facing the screen. Some of them are down, as if someone had just stood up.
            BlockState seat = Blocks.RED_NETHER_BRICK_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH);
            if (g.r(wx, wz, 4003) < 0.08) seat = Blocks.RED_NETHER_BRICK_SLAB.defaultBlockState();
            g.set(wx, FLOOR + r + 1, wz, seat);
        }
        if (oz == 3 && ox == 20) g.set(wx, FLOOR + h + 1, wz, g.light(P.LIGHT, true)); // the booth's one bulb
    }

    // ---------------------------------------------------------------- level 55: the tunnels

    private static void tunnels(G g, int wx, int wz) {
        Cell c = g.maze(S.L55, wx, wz);
        if (c.wall || c.kind != 0) return;
        int h = S.L55.h;
        // Pipes along the ceiling. Duck, or don't; they're just out of reach of your head.
        if (c.oz == 2 && g.r(c.cx, c.cz, 5501) < 0.55 && g.get(wx, FLOOR + h + 1, wz).equals(P.DARK_CONCRETE)) {
            g.set(wx, FLOOR + h, wz, P.PIPE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        } else if (c.ox == 2 && g.r(c.cx, c.cz, 5502) < 0.4 && g.get(wx, FLOOR + h + 1, wz).equals(P.DARK_CONCRETE)) {
            g.set(wx, FLOOR + h, wz, P.PIPE.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        } else if (g.r(wx, wz, 5503) < 0.01) {
            g.set(wx, FLOOR + 1, wz, Blocks.IRON_TRAPDOOR.defaultBlockState()); // a grate over nothing you can see
        }
    }

    private static BlockState plastic(double v) {
        int i = (int) Math.floor(Math.abs(v) * 6) % 6;
        return switch (i) {
            case 0 -> P.PLASTIC_RED;
            case 1 -> P.PLASTIC_BLUE;
            case 2 -> P.PLASTIC_YELLOW;
            case 3 -> P.PLASTIC_GREEN;
            case 4 -> P.PLASTIC_WHITE;
            default -> P.PLASTIC_GREY;
        };
    }

    /** Unanchored parts, hanging where they were dropped. Gravity was never turned on. */
    private static void floatingPart(G g, int wx, int wz) {
        int cx = Math.floorDiv(wx, 12), cz = Math.floorDiv(wz, 12);
        double v = g.r(cx, cz, 8010);
        if (v > 0.22) return;
        int ox = Math.floorMod(wx, 12), oz = Math.floorMod(wz, 12);
        int w = 2 + (int) (g.r(cx, cz, 8011) * 5), d = 1 + (int) (g.r(cx, cz, 8012) * 3);
        int y = FLOOR + 4 + (int) (g.r(cx, cz, 8013) * 30);
        int thick = 1 + (int) (g.r(cx, cz, 8014) * 2);
        if (ox >= 3 && ox < 3 + w && oz >= 4 && oz < 4 + d) g.fill(wx, wz, y, y + thick - 1, plastic(g.r(cx, cz, 8015)));
    }

    /** An obby. Every checkpoint reached by nobody. */
    private static void obby(G g, int wx, int wz, int ox, int oz) {
        if (oz < 40 || oz > 52 || ox < 8 || ox > 88) return;
        int step = (ox - 8) / 4, within = (ox - 8) % 4;
        int y = FLOOR + 1 + Math.min(step, 14);
        boolean platform = within < 2 && (oz == 45 || oz == 46);
        boolean wide = ox >= 84 && oz >= 42 && oz <= 50; // the last one, with a flag nobody will see
        if (wide) {
            g.set(wx, FLOOR + 15, wz, P.PLASTIC_GREEN);
            if (ox == 86 && oz == 46) g.fill(wx, wz, FLOOR + 16, FLOOR + 20, P.PLASTIC_WHITE);
            if (ox == 87 && oz == 46) g.fill(wx, wz, FLOOR + 19, FLOOR + 20, P.PLASTIC_RED);
        } else if (platform) {
            g.set(wx, y, wz, step % 3 == 2 ? P.PLASTIC_RED : P.PLASTIC_BLUE);
        }
    }

    /** A house someone downloaded and dropped in. Walls, a roof, a door hole. The only place it can't see you. */
    private static void freeModelHouse(G g, int wx, int wz, int ox, int oz, int tx, int tz) {
        int x0 = 40, x1 = 54, z0 = 40, z1 = 52, wallTop = FLOOR + 5;
        if (ox < x0 || ox > x1 || oz < z0 || oz > z1) return;
        boolean edge = ox == x0 || ox == x1 || oz == z0 || oz == z1;
        g.set(wx, FLOOR, wz, P.PLASTIC_WHITE);
        g.set(wx, wallTop + 1, wz, P.PLASTIC_RED); // the roof
        if (!edge) {
            if (ox == 47 && oz == 47) g.set(wx, FLOOR + 1, wz, P.PLASTIC_GREY); // a table with nothing on it
            return;
        }
        g.fill(wx, wz, FLOOR + 1, wallTop, P.PLASTIC_WHITE);
        if (oz == z1 && (ox == 46 || ox == 47)) g.fill(wx, wz, FLOOR + 1, FLOOR + 2, Blocks.AIR.defaultBlockState());
        else if ((ox == x0 || ox == x1) && (oz == 45 || oz == 46)) g.fill(wx, wz, FLOOR + 2, FLOOR + 3, Blocks.GLASS.defaultBlockState());
        else if (oz == z0 && ox == 47) {
            double v = g.r(tx, tz, 8020);
            if (v < 0.5) g.door(wx, wz, v < 0.38 ? P.EXIT : P.HUB_DOOR, Direction.SOUTH);
        }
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
        static final BlockState STAINED_CEILING = ModBlocks.STAINED_CEILING_TILE.get().defaultBlockState();
        static final BlockState CEILING_VENT = ModBlocks.CEILING_VENT.get().defaultBlockState();
        static final BlockState STAINED_WALLPAPER = ModBlocks.STAINED_WALLPAPER.get().defaultBlockState();
        static final BlockState ROTTEN_CARPET = ModBlocks.ROTTEN_CARPET.get().defaultBlockState();
        static final BlockState APARTMENT_WALLPAPER = ModBlocks.APARTMENT_WALLPAPER.get().defaultBlockState();
        static final BlockState APARTMENT_CARPET = ModBlocks.APARTMENT_CARPET.get().defaultBlockState();
        static final BlockState LINOLEUM = ModBlocks.LINOLEUM.get().defaultBlockState();
        static final BlockState HOSPITAL_WALL = ModBlocks.HOSPITAL_WALL.get().defaultBlockState();
        static final BlockState NURSERY_WALLPAPER = ModBlocks.NURSERY_WALLPAPER.get().defaultBlockState();
        static final BlockState PLAYROOM_CARPET = ModBlocks.PLAYROOM_CARPET.get().defaultBlockState();
        static final BlockState BOX = ModBlocks.CARDBOARD_BOX.get().defaultBlockState();
        static final BlockState PARKING_LINE = ModBlocks.PARKING_LINE.get().defaultBlockState();
        static final BlockState TERMINAL_CARPET = ModBlocks.TERMINAL_CARPET.get().defaultBlockState();
        static final BlockState MALL_TILE = ModBlocks.MALL_TILE.get().defaultBlockState();
        static final BlockState WAITING_WALL = ModBlocks.WAITING_ROOM_WALL.get().defaultBlockState();
        static final BlockState LOCKER = ModBlocks.LOCKER.get().defaultBlockState();
        static final BlockState CHALKBOARD = ModBlocks.CHALKBOARD.get().defaultBlockState();
        static final BlockState OUTLET = ModBlocks.OUTLET.get().defaultBlockState();
        static final BlockState WALL_VENT = ModBlocks.WALL_VENT.get().defaultBlockState();
        static final BlockState EXIT_SIGN = ModBlocks.EXIT_SIGN.get().defaultBlockState();
        static final BlockState PARTY_CARPET = ModBlocks.PARTY_CARPET.get().defaultBlockState();
        static final BlockState PARTY_WALLPAPER = ModBlocks.PARTY_WALLPAPER.get().defaultBlockState();
        static final BlockState BALLOON_RED = ModBlocks.BALLOON_RED.get().defaultBlockState();
        static final BlockState BALLOON_YELLOW = ModBlocks.BALLOON_YELLOW.get().defaultBlockState();
        static final BlockState BALLOON_BLUE = ModBlocks.BALLOON_BLUE.get().defaultBlockState();
        static final BlockState STREAMER = ModBlocks.STREAMER.get().defaultBlockState();
        static final BlockState SMILEY = ModBlocks.SMILEY_DECAL.get().defaultBlockState();
        static final BlockState PARTY_EXIT = ModBlocks.PARTY_EXIT_DOOR.get().defaultBlockState();
        static final BlockState PARTY_CAKE = ModBlocks.PARTY_CAKE.get().defaultBlockState();
        static final BlockState BASEPLATE = ModBlocks.BASEPLATE.get().defaultBlockState();
        static final BlockState SKY = ModBlocks.SKY_PANEL.get().defaultBlockState();
        static final BlockState SPAWN_PAD = ModBlocks.SPAWN_PAD.get().defaultBlockState();
        static final BlockState PLASTIC_RED = ModBlocks.PLASTIC_RED.get().defaultBlockState();
        static final BlockState PLASTIC_BLUE = ModBlocks.PLASTIC_BLUE.get().defaultBlockState();
        static final BlockState PLASTIC_YELLOW = ModBlocks.PLASTIC_YELLOW.get().defaultBlockState();
        static final BlockState PLASTIC_GREEN = ModBlocks.PLASTIC_GREEN.get().defaultBlockState();
        static final BlockState PLASTIC_GREY = ModBlocks.PLASTIC_GREY.get().defaultBlockState();
        static final BlockState PLASTIC_WHITE = ModBlocks.PLASTIC_WHITE.get().defaultBlockState();
        static final BlockState WATER = Blocks.WATER.defaultBlockState();
        static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();
        static final BlockState LAUNDROMAT = ModBlocks.LAUNDROMAT_TILE.get().defaultBlockState();
        static final BlockState WASHER = ModBlocks.WASHING_MACHINE.get().defaultBlockState();
        static final BlockState STAIRWELL_WALL = ModBlocks.STAIRWELL_WALL.get().defaultBlockState();
        static final BlockState RAISED_FLOOR = ModBlocks.RAISED_FLOOR.get().defaultBlockState();
        static final BlockState SERVER_RACK = ModBlocks.SERVER_RACK.get().defaultBlockState();
        static final BlockState THEATRE_CARPET = ModBlocks.THEATRE_CARPET.get().defaultBlockState();
        static final BlockState VELVET_CURTAIN = ModBlocks.VELVET_CURTAIN.get().defaultBlockState();
        static final BlockState SCREEN = ModBlocks.PROJECTOR_SCREEN.get().defaultBlockState();
    }

    /** Maze styles. Cells are walled on their west and north edges; doorways are cut in the middle. */
    private static final class S {
        static final Style L0 = new Style(100, 8, 5).walls(0.48, 0.45).blocks(P.WET_CARPET, P.WALLPAPER, P.CEILING, P.CONCRETE)
                .lights(P.LIGHT, 0.8, 4, 0.04).specials(1 / 1400.0, 1 / 1100.0).voids(0.07).fixtures(0.02, 0.012).stains(0.035, 0.012);
        static final Style L02 = new Style(20, 9, BackroomsLevel.LEVEL_0_2.height()).walls(0.55, 0.4)
                .blocks(P.ROTTEN_CARPET, P.STAINED_WALLPAPER, P.STAINED_CEILING, P.CONCRETE)
                .lights(P.LIGHT, 0.35, 4, 0.45).specials(1 / 1800.0, 1 / 1500.0).fixtures(0.015, 0.02);
        static final Style L14 = new Style(1400, 10, BackroomsLevel.LEVEL_14.height()).walls(0.42, 0.8)
                .blocks(P.LINOLEUM, P.HOSPITAL_WALL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.6, 5, 0.25)
                .specials(1 / 1200.0, 1 / 1000.0).fixtures(0.025, 0.01).stains(0.02, 0.01);
        static final Style L1 = new Style(200, 24, BackroomsLevel.LEVEL_1.height()).walls(0.16, 0.9).posts()
                .blocks(P.WAREHOUSE_FLOOR, P.CONCRETE, P.INDUSTRIAL, P.CONCRETE).lights(P.LIGHT, 0.45, 8, 0.1).specials(1 / 300.0, 1 / 250.0);
        static final Style L2 = new Style(300, 5, BackroomsLevel.LEVEL_2.height()).walls(0.62, 0.3).posts()
                .blocks(P.DARK_CONCRETE, P.CONCRETE, P.INDUSTRIAL, P.CONCRETE).lights(P.LIGHT, 0.3, 5, 0.2).specials(1 / 2500.0, 1 / 2000.0);
        static final Style L3 = new Style(400, 7, BackroomsLevel.LEVEL_3.height()).walls(0.5, 0.5)
                .blocks(P.DARK_CONCRETE, P.INDUSTRIAL, P.DARK_CONCRETE, P.CONCRETE).lights(P.LIGHT, 0.55, 7, 0.85).specials(1 / 2000.0, 1 / 1600.0);
        static final Style L4 = new Style(500, 12, BackroomsLevel.LEVEL_4.height()).walls(0.28, 0.7)
                .blocks(P.OFFICE_CARPET, P.OFFICE_WALL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.7, 4, 0.05).specials(1 / 1200.0, 1 / 1000.0)
                .voids(0.06).fixtures(0.03, 0.01).stains(0.02, 0.015);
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
        // Bright, every light working, no exits in the usual places.
        static final Style FUN = new Style(7000, 9, BackroomsLevel.LEVEL_FUN.height()).walls(0.4, 0.7)
                .blocks(P.PARTY_CARPET, P.PARTY_WALLPAPER, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.97, 4, 0)
                .specials(0, 0).fixtures(0.012, 0);
        static final Style L15 = new Style(1500, 24, BackroomsLevel.LEVEL_15.height()).walls(0.35, 0.8)
                .blocks(P.LAUNDROMAT, P.WAITING_WALL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.9, 4, 0.08)
                .specials(1 / 300.0, 1 / 260.0).fixtures(0.03, 0.01).stains(0.02, 0.01);
        static final Style L26 = new Style(2600, 12, BackroomsLevel.LEVEL_26.height()).walls(0.32, 0.7)
                .blocks(P.OFFICE_CARPET, P.OFFICE_WALL, P.STAINED_CEILING, P.CONCRETE).lights(P.LIGHT, 0.4, 4, 0.5)
                .specials(1 / 1100.0, 1 / 900.0).fixtures(0.02, 0.01).stains(0.25, 0.03);
        static final Style L33 = new Style(3300, 14, BackroomsLevel.LEVEL_33.height()).walls(0.3, 0.8)
                .blocks(P.RAISED_FLOOR, P.INDUSTRIAL, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.35, 7, 0.05)
                .specials(1 / 500.0, 1 / 420.0).fixtures(0, 0.03);
        static final Style L55 = new Style(5500, 5, BackroomsLevel.LEVEL_55.height()).walls(0.68, 0.45).posts()
                .blocks(P.DARK_CONCRETE, P.CONCRETE, P.DARK_CONCRETE, P.CONCRETE).lights(P.EMERGENCY, 0.4, 5, 0.3)
                .specials(1 / 2200.0, 1 / 1800.0);
        static final Style L3999 = new Style(39990, 8, BackroomsLevel.LEVEL_3999.height()).walls(0.48, 0.45)
                .blocks(P.WET_CARPET, P.WALLPAPER, P.CEILING, P.CONCRETE).lights(P.LIGHT, 0.8, 4, 0).specials(1 / 1400.0, 0)
                .fixtures(0.02, 0.012);
    }

    static final class Style {
        final int salt, cell, h;
        double wallP = 0.5, doorP = 0.5, lightChance, flicker, exitChance, hubChance;
        /** Chance a 6x6-cell region has no inner walls at all: a hall far too big for anything. */
        double voidP;
        double outletP, ventP, stainP, ceilingVentP;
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
        Style voids(double p) { this.voidP = p; return this; }
        Style fixtures(double outlet, double vent) { this.outletP = outlet; this.ventP = vent; return this; }
        Style stains(double stain, double ceilingVent) { this.stainP = stain; this.ceilingVentP = ceilingVent; return this; }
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

        BlockState get(int wx, int y, int wz) {
            m.set(wx, y, wz);
            return chunk.getBlockState(m);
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

        boolean open(Style s, int cx, int cz) {
            return s.voidP > 0 && r(Math.floorDiv(cx, 6), Math.floorDiv(cz, 6), s.salt + 11) < s.voidP;
        }

        boolean westWall(Style s, int cx, int cz) {
            return kind(s, cx, cz) != 0 || kind(s, cx - 1, cz) != 0 || (!open(s, cx, cz) && r(cx, cz, s.salt + 1) < s.wallP);
        }

        boolean northWall(Style s, int cx, int cz) {
            return kind(s, cx, cz) != 0 || kind(s, cx, cz - 1) != 0 || (!open(s, cx, cz) && r(cx, cz, s.salt + 2) < s.wallP);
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
                } else if (s.stainP > 0) {
                    // Water got into the ceiling a long time ago. Some of the tiles have a vent where a light should be.
                    double v = r(wx, wz, s.salt + 8);
                    if (v < s.stainP) set(wx, FLOOR + s.h + 1, wz, P.STAINED_CEILING);
                    else if (v < s.stainP + s.ceilingVentP) set(wx, FLOOR + s.h + 1, wz, P.CEILING_VENT);
                }
                fixtures(s, c, wx, wz);
            }
            if (c.kind != 0) {
                int mid = s.cell / 2;
                if (c.oz == 0 && c.ox == mid) {
                    door(wx, wz, c.kind == 1 ? P.EXIT : P.HUB_DOOR, Direction.SOUTH);
                } else if (!c.wall && c.ox == mid && c.oz == mid) {
                    set(wx, FLOOR + s.h + 1, wz, light(P.LIGHT, false));
                } else if (c.kind == 1 && c.oz == 1 && c.ox == mid && s.h >= 4) {
                    set(wx, FLOOR + 3, wz, P.EXIT_SIGN.setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
                }
            }
            return c;
        }

        /** Outlets low on the wall and vents high on it, on solid wall only. Nothing is plugged in. */
        private void fixtures(Style s, Cell c, int wx, int wz) {
            if (s.outletP <= 0 && s.ventP <= 0) return;
            Direction facing = null;
            if (c.ox == 1 && c.oz != 0 && c.westWall && !(westDoor(s, c.cx, c.cz) && gap(s, c.oz))) facing = Direction.EAST;
            else if (c.oz == 1 && c.ox != 0 && c.northWall && !(northDoor(s, c.cx, c.cz) && gap(s, c.ox))) facing = Direction.SOUTH;
            if (facing == null || c.kind != 0) return;
            double v = r(wx, wz, s.salt + 9);
            if (v < s.outletP) set(wx, FLOOR + 1, wz, P.OUTLET.setValue(HorizontalDirectionalBlock.FACING, facing));
            else if (v < s.outletP + s.ventP && s.h >= 4) set(wx, FLOOR + s.h, wz, P.WALL_VENT.setValue(HorizontalDirectionalBlock.FACING, facing));
        }
    }
}
