package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code /perimeterinfo [pos]} — scans up to a 64-block radius around {@code pos} for hostile spawnable spots.
 */
public final class PerimeterInfoCommand {
    private static final int MAX_RADIUS = 64;

    private PerimeterInfoCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("perimeterinfo")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandPerimeterInfo))
            .executes(ctx -> scan(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition())))
            .then(Commands.argument("pos", BlockPosArgument.blockPos())
                .executes(ctx -> scan(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))));
    }

    private static int scan(CommandSourceStack src, BlockPos center) {
        ServerLevel level = src.getLevel();
        int radius = MAX_RADIUS;
        int radiusSq = radius * radius;
        int minY = level.getMinY();
        int maxY = level.getMaxY();

        int spawnableCount = 0;
        int highestY = Integer.MIN_VALUE;
        List<BlockPos> samples = new ArrayList<>(10);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos abovePos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos belowPos = new BlockPos.MutableBlockPos();

        int top = Math.min(maxY - 2, center.getY() + radius);
        int bot = Math.max(minY + 1, center.getY() - radius);

        for (int dx = -radius; dx <= radius; dx++) {
            int dxSq = dx * dx;
            int x = center.getX() + dx;
            for (int dz = -radius; dz <= radius; dz++) {
                int horizSq = dxSq + dz * dz;
                if (horizSq > radiusSq) continue;
                int z = center.getZ() + dz;
                cursor.set(x, center.getY(), z);
                if (!level.isLoaded(cursor)) continue;

                for (int y = bot; y <= top; y++) {
                    int dy = y - center.getY();
                    if (horizSq + dy * dy > radiusSq) continue;
                    cursor.set(x, y, z);
                    BlockState feet = level.getBlockState(cursor);
                    if (!feet.isAir()) continue;
                    abovePos.set(x, y + 1, z);
                    if (!level.getBlockState(abovePos).isAir()) continue;
                    belowPos.set(x, y - 1, z);
                    if (!level.getBlockState(belowPos).isFaceSturdy(level, belowPos, Direction.UP)) continue;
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
        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.perimeterinfo.header",
            String.valueOf(radius),
            center.toShortString()
        ).withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> (total > 0
            ? TranslationUtil.trans("world_inspect.command.perimeterinfo.summary_with_y", String.valueOf(total), String.valueOf(high))
            : TranslationUtil.trans("world_inspect.command.perimeterinfo.summary", String.valueOf(total)))
            .withStyle(total == 0 ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        for (BlockPos s : samples) {
            src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.perimeterinfo.sample", s.toShortString()).withStyle(ChatFormatting.GRAY), false);
        }
        return total;
    }
}
