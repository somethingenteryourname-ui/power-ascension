package dev.powerascension.world;

import dev.powerascension.Config;
import dev.powerascension.PowerAscension;
import dev.powerascension.block.ModBlocks;
import dev.powerascension.mob.Awakened;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * A ruined Ascension Temple: a cracked stone platform with broken pillars, gold trim, a hidden magma trap,
 * an Ascension Altar, a loot chest and a Temple Guardian (a big Awakened wither skeleton).
 */
public class TempleFeature extends Feature<DefaultFeatureConfig> {

    public static final RegistryKey<LootTable> LOOT = RegistryKey.of(RegistryKeys.LOOT_TABLE, PowerAscension.id("chests/ascension_temple"));

    public TempleFeature() {
        super(DefaultFeatureConfig.CODEC);
    }

    private static BlockState floor(Random r) {
        int n = r.nextInt(10);
        if (n < 4) return Blocks.STONE_BRICKS.getDefaultState();
        if (n < 6) return Blocks.CRACKED_STONE_BRICKS.getDefaultState();
        if (n < 8) return Blocks.MOSSY_STONE_BRICKS.getDefaultState();
        if (n < 9) return Blocks.CHISELED_STONE_BRICKS.getDefaultState();
        return Blocks.POLISHED_ANDESITE.getDefaultState();
    }

    /**
     * The first free spot above solid ground at (x, z), scanning down from a little above {@code nearY}.
     * Works both while the world is generating and for /place in a finished world.
     */
    private static int groundY(StructureWorldAccess w, int x, int z, int nearY) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, nearY + 24, z);
        for (int y = nearY + 24; y > nearY - 40; y--) {
            m.setY(y);
            BlockState st = w.getBlockState(m);
            if (!st.isAir() && st.isSolidBlock(w, m) && !st.isIn(net.minecraft.registry.tag.BlockTags.LEAVES)
                    && !st.isIn(net.minecraft.registry.tag.BlockTags.LOGS)) {
                return y + 1;
            }
            if (!st.getFluidState().isEmpty()) return y + 1;
        }
        return Integer.MIN_VALUE;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> ctx) {
        if (!Config.get().temples) return false;
        StructureWorldAccess w = ctx.getWorld();
        Random r = ctx.getRandom();
        BlockPos origin = ctx.getOrigin();
        BlockPos c = origin;
        // only on fairly flat dry land
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dz = -6; dz <= 6; dz += 3) {
                int h = groundY(w, c.getX() + dx, c.getZ() + dz, origin.getY());
                if (h == Integer.MIN_VALUE) return false;
                min = Math.min(min, h);
                max = Math.max(max, h);
                if (!w.getFluidState(new BlockPos(c.getX() + dx, h - 1, c.getZ() + dz)).isEmpty()) return false;
            }
        }
        if (max - min > 4) return false;
        int base = min;
        BlockPos center = new BlockPos(c.getX(), base, c.getZ());
        int R = 6;
        // platform + foundation, clear space above
        for (int dx = -R; dx <= R; dx++) {
            for (int dz = -R; dz <= R; dz++) {
                if (dx * dx + dz * dz > R * R + 3) continue;
                BlockPos top = center.add(dx, -1, dz);
                for (int dy = 0; dy < 4; dy++) w.setBlockState(top.down(dy), dy == 0 ? floor(r) : Blocks.STONE_BRICKS.getDefaultState(), 2);
                for (int dy = 0; dy < 7; dy++) w.setBlockState(top.up(1 + dy), Blocks.AIR.getDefaultState(), 2);
                if (r.nextInt(7) == 0 && Math.abs(dx) + Math.abs(dz) > 3) w.setBlockState(top.up(), Blocks.MOSS_CARPET.getDefaultState(), 2);
            }
        }
        // gold trim ring
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI * 2 / 32;
            BlockPos p = center.add((int) Math.round(Math.cos(a) * (R - 1)), -1, (int) Math.round(Math.sin(a) * (R - 1)));
            if (r.nextInt(3) != 0) w.setBlockState(p, Blocks.GOLD_BLOCK.getDefaultState(), 2);
        }
        // broken pillars
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI * 2 / 6 + 0.3;
            BlockPos p = center.add((int) Math.round(Math.cos(a) * (R - 2)), 0, (int) Math.round(Math.sin(a) * (R - 2)));
            int h = 2 + r.nextInt(4);
            for (int dy = 0; dy < h; dy++) {
                BlockState st = dy == h - 1 && r.nextBoolean() ? Blocks.CHISELED_STONE_BRICKS.getDefaultState()
                        : (r.nextInt(3) == 0 ? Blocks.CRACKED_STONE_BRICKS.getDefaultState() : Blocks.STONE_BRICK_WALL.getDefaultState());
                if (dy == 0) st = Blocks.CHISELED_STONE_BRICKS.getDefaultState();
                w.setBlockState(p.up(dy), st, 2);
            }
            if (h >= 4 && r.nextBoolean()) w.setBlockState(p.up(h), Blocks.LANTERN.getDefaultState(), 2);
            if (r.nextInt(3) == 0) w.setBlockState(p.add(1, 0, 0), Blocks.COBWEB.getDefaultState(), 2);
        }
        // central dais with the altar and the chest
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                w.setBlockState(center.add(dx, 0, dz), Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState(), 2);
            }
        }
        w.setBlockState(center.up(), ModBlocks.ASCENSION_ALTAR.getDefaultState(), 2);
        BlockPos chestPos = center.add(0, 1, 2);
        w.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.SOUTH), 2);
        BlockEntity be = w.getBlockEntity(chestPos);
        if (be instanceof ChestBlockEntity chest) chest.setLootTable(LOOT, r.nextLong());
        // trap: hidden magma under moss in front of the chest
        for (int dx = -1; dx <= 1; dx++) {
            BlockPos t = center.add(dx, -1, 4);
            w.setBlockState(t, Blocks.MAGMA_BLOCK.getDefaultState(), 2);
            w.setBlockState(t.up(), Blocks.MOSS_CARPET.getDefaultState(), 2);
        }
        // candles on the corners of the dais
        for (int[] d : new int[][]{{2, 1}, {-2, 1}, {2, -1}, {-2, -1}}) {
            w.setBlockState(center.add(d[0], 1, d[1]), Blocks.CANDLE.getDefaultState().with(Properties.CANDLES, 3).with(Properties.LIT, true), 2);
        }
        // the guardian
        try {
            MobEntity guardian = EntityType.WITHER_SKELETON.create(w.toServerWorld(), SpawnReason.STRUCTURE);
            if (guardian != null) {
                guardian.refreshPositionAndAngles(center.getX() + 0.5, center.getY() + 1, center.getZ() - 2.5, r.nextFloat() * 360, 0);
                guardian.addCommandTag(Awakened.GUARDIAN);
                guardian.setPersistent();
                w.spawnEntityAndPassengers(guardian);
            }
        } catch (Throwable t) {
            PowerAscension.LOG.warn("Could not place temple guardian", t);
        }
        return true;
    }
}
