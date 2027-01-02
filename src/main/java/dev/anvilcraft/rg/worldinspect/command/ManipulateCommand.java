package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * {@code /manipulate block|entity|chunk} — TIS server-side block/light/chunk/entity update trigger.
 */
public final class ManipulateCommand {
    private ManipulateCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("manipulate")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandManipulate))
            .then(Commands.literal("block")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> {
                        ServerLevel level = ctx.getSource().getLevel();
                        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                        BlockState state = level.getBlockState(pos);
                        level.updateNeighborsAt(pos, state.getBlock());
                        level.getLightEngine().checkBlock(pos);
                        level.getChunkSource().blockChanged(pos);
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.manipulate.block", pos.toShortString())
                            .withStyle(ChatFormatting.GREEN), true);
                        return 1;
                    })))
            .then(Commands.literal("chunk")
                .executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    BlockPos pos = BlockPos.containing(ctx.getSource().getPosition());
                    ChunkPos cp = new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4);
                    level.getChunkSource().getLightEngine().tryScheduleUpdate();
                    ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.manipulate.chunk", cp.toString())
                        .withStyle(ChatFormatting.AQUA), true);
                    return 1;
                }))
            .then(Commands.literal("entity")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .executes(ctx -> {
                        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
                        for (Entity e : targets) {
                            e.setPos(e.getX(), e.getY(), e.getZ());
                            e.setDeltaMovement(e.getDeltaMovement());
                        }
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.manipulate.entity", String.valueOf(targets.size()))
                            .withStyle(ChatFormatting.GREEN), true);
                        return targets.size();
                    }))));
    }
}
