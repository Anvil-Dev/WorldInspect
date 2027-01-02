package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /draw sphere|ball|cylinder|diamond|pyramid|cuboid <center> <radius> <block>}.
 */
public final class DrawCommand {
    private static final int MAX_BLOCKS = 65536;

    private DrawCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext) {
        var root = Commands.literal("draw")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandDraw));

        for (String shape : new String[]{"sphere", "ball", "cylinder", "diamond", "pyramid", "cuboid"}) {
            root.then(Commands.literal(shape)
                .then(Commands.argument("center", BlockPosArgument.blockPos())
                    .then(Commands.argument("radius", IntegerArgument.integer(1, 64))
                        .then(Commands.argument("block", BlockStateArgument.block())
                            .executes(ctx -> {
                                CommandSourceStack src = ctx.getSource();
                                BlockPos center = BlockPosArgument.getLoadedBlockPos(ctx, "center");
                                int r = IntegerArgument.getInteger(ctx, "radius");
                                BlockState state = BlockStateArgument.getBlock(ctx, "block").getState();
                                int matched = countShapeBlocks(src.getLevel(), shape, center, r);
                                if (matched > MAX_BLOCKS) {
                                    src.sendFailure(TranslationUtil.trans(
                                        "world_inspect.command.draw.cap_exceeded",
                                        String.valueOf(matched),
                                        String.valueOf(MAX_BLOCKS)
                                    ));
                                    return 0;
                                }
                                int placed = drawShape(src.getLevel(), shape, center, r, state);
                                src.sendSuccess(() -> TranslationUtil.trans(
                                    "world_inspect.command.draw.success",
                                    shape,
                                    String.valueOf(r),
                                    String.valueOf(placed)
                                ).withStyle(ChatFormatting.GREEN), true);
                                return placed;
                            })))));
        }
        dispatcher.register(root);
    }

    private static boolean matchesShape(String shape, int dx, int dy, int dz, int r, double rOuter, double rInner) {
        return switch (shape) {
            case "ball" -> (dx * dx + dy * dy + dz * dz) <= rOuter;
            case "sphere" -> {
                int d2 = dx * dx + dy * dy + dz * dz;
                yield d2 <= rOuter && d2 >= rInner;
            }
            case "cylinder" -> (dx * dx + dz * dz) <= rOuter;
            case "diamond" -> (Math.abs(dx) + Math.abs(dy) + Math.abs(dz)) <= r;
            case "pyramid" -> {
                int layerR = r - dy;
                yield layerR >= 0 && Math.abs(dx) <= layerR && Math.abs(dz) <= layerR;
            }
            case "cuboid" -> true;
            default -> false;
        };
    }

    private static int countShapeBlocks(ServerLevel level, String shape, BlockPos center, int r) {
        int count = 0;
        double rOuter = (r + 0.5) * (r + 0.5);
        double rInner = Math.max(0.0, (r - 0.5) * (r - 0.5));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int minY = shape.equals("pyramid") ? 0 : -r;

        for (int dy = minY; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (!matchesShape(shape, dx, dy, dz, r, rOuter, rInner)) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isInWorldBounds(cursor)) continue;
                    count++;
                    if (count > MAX_BLOCKS) {
                        return count;
                    }
                }
            }
        }
        return count;
    }

    private static int drawShape(ServerLevel level, String shape, BlockPos center, int r, BlockState state) {
        int count = 0;
        double rOuter = (r + 0.5) * (r + 0.5);
        double rInner = Math.max(0.0, (r - 0.5) * (r - 0.5));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        int minY = shape.equals("pyramid") ? 0 : -r;
        int maxY = r;

        for (int dy = minY; dy <= maxY; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (!matchesShape(shape, dx, dy, dz, r, rOuter, rInner)) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isInWorldBounds(cursor) || !level.isLoaded(cursor)) continue;
                    if (level.setBlock(cursor, state, 2)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }
}
