package me.imdanix.things.mechanisms;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

public final class PipeTracer {
    private PipeTracer() { }

    public static Result trace(World world, Block origin, BlockFace facing, int maxLength) {
        int ox = origin.getX();
        int oz = origin.getZ();
        int cx = ox + facing.getModX();
        int cy = origin.getY() + facing.getModY();
        int cz = oz + facing.getModZ();

        if (isUnloaded(world, ox >> 4, oz >> 4, cx, cz)) {
            return Result.Blocked.INSTANCE;
        }
        BlockData data = world.getBlockData(cx, cy, cz);
        if (!Mechanisms.isPipe(data.getMaterial())) {
            return Result.None.INSTANCE;
        }

        BlockFace dir = facing;
        int length = 1;

        while (true) {
            if (data instanceof Directional directional) {
                dir = directional.getFacing().getOppositeFace();
            }

            int nx = cx + dir.getModX();
            int ny = cy + dir.getModY();
            int nz = cz + dir.getModZ();
            if (isUnloaded(world, cx >> 4, cz >> 4, nx, nz)) {
                return Result.Blocked.INSTANCE;
            }
            BlockData next = world.getBlockData(nx, ny, nz);
            if (!Mechanisms.isPipe(next.getMaterial())) {
                return new Result.End(world.getBlockAt(cx, cy, cz), world.getBlockAt(nx, ny, nz), dir);
            }
            if (length >= maxLength) {
                return Result.Blocked.INSTANCE;
            }
            cx = nx;
            cy = ny;
            cz = nz;
            data = next;
            length++;
        }
    }

    private static boolean isUnloaded(World world, int fromChunkX, int fromChunkZ, int toX, int toZ) {
        int chunkX = toX >> 4;
        int chunkZ = toZ >> 4;
        return (chunkX != fromChunkX || chunkZ != fromChunkZ) && !world.isChunkLoaded(chunkX, chunkZ);
    }

    public sealed interface Result permits Result.None, Result.Blocked, Result.End {
        enum None implements Result {
            INSTANCE
        }

        enum Blocked implements Result {
            INSTANCE
        }

        record End(Block lastRod, Block exitBlock, BlockFace direction) implements Result { }
    }
}
