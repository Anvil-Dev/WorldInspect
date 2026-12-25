package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /perimeterinfo [pos]} — scans a 128-block radius around {@code pos} for hostile spawnable spots.
 */
public final class PerimeterInfoCommand {
    private PerimeterInfoCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("perimeterinfo")
            .requires(src -> PermissionHelper.canUse(src, WorldInspectServerRules.commandPerimeterInfo))
            .executes(ctx -> scan(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition())))
            .then(Commands.argument("pos", BlockPosArgument.blockPos())
                .executes(ctx -> scan(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))));
    }

    private static int scan(CommandSourceStack src, BlockPos center) {
        ServerLevel level = src.getLevel();
        int radius = 128;
        int radiusSq = radius * radius;
        int minY = level.getMinY();
        int maxY = level.getMaxY();

        int spawnableCount = 0;
        int highestY = Integer.MIN_VALUE;
        List<BlockPos> samples = new ArrayList<>(10);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSq) continue;
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!level.isLoaded(new BlockPos(x, center.getY(), z))) continue;

                int top = Math.min(maxY - 2, center.getY() + radius);
                int bot = Math.max(minY + 1, center.getY() - radius);
                for (int y = bot; y <= top; y++) {
                    int dy = y - center.getY();
                    if (dx * dx + dy * dy + dz * dz > radiusSq) continue;
                    cursor.set(x, y, z);
                    BlockState feet = level.getBlockState(cursor);
                    if (!feet.isAir()) continue;
                    BlockState head = level.getBlockState(cursor.above());
                    if (!head.isAir()) continue;
                    BlockState below = level.getBlockState(cursor.below());
                    if (!below.isFaceSturdy(level, cursor.below(), net.minecraft.core.Direction.UP)) continue;
                    if (level.getBrightness(LightLayer.BLOCK, cursor) > 0) continue;

                    spawnableCount++;
                    if (y > highestY) highestY = y;
                    if (samples.size() < 8) {
                        samples.add(cursor.immutable());
                    }
                }
            }
        }

        final int total = spawnableCount;
        final int high = highestY;
        src.sendSuccess(() -> Component.literal("=== Perimeter Info (r=128 around " + center.toShortString() + ") ===").withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> Component.literal("Spawnable spots: " + total + (total > 0 ? " | Highest Y: " + high : ""))
            .withStyle(total == 0 ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        for (BlockPos s : samples) {
            src.sendSuccess(() -> Component.literal("  Sample: [" + s.toShortString() + "]").withStyle(ChatFormatting.GRAY), false);
        }
        return total;
    }
}
