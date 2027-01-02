package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import net.minecraft.commands.arguments.DoubleArgument;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * {@code /raycast block|entity <length>} — TIS raycast inspection from player eye position.
 */
public final class RaycastCommand {
    private RaycastCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("raycast")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandRaycast))
            .then(Commands.literal("block")
                .then(Commands.argument("length", DoubleArgument.doubleArg(1.0, 256.0))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        double len = DoubleArgument.getDouble(ctx, "length");
                        Vec3 eye = player.getEyePosition();
                        Vec3 end = eye.add(player.getLookAngle().scale(len));
                        BlockHitResult hit = ctx.getSource().getLevel().clip(new ClipContext(
                            eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player
                        ));
                        if (hit.getType() == HitResult.Type.MISS) {
                            ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.raycast.miss_block", String.valueOf(len)).withStyle(ChatFormatting.YELLOW), false);
                            return 0;
                        }
                        var pos = hit.getBlockPos();
                        var state = ctx.getSource().getLevel().getBlockState(pos);
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans(
                            "world_inspect.command.raycast.hit_block",
                            id,
                            pos.toShortString(),
                            hit.getDirection().getName(),
                            String.format(Locale.ROOT, "%.2f", eye.distanceTo(hit.getLocation()))
                        ).withStyle(ChatFormatting.AQUA), false);
                        return 1;
                    })))
            .then(Commands.literal("entity")
                .then(Commands.argument("length", DoubleArgument.doubleArg(1.0, 256.0))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        double len = DoubleArgument.getDouble(ctx, "length");
                        Vec3 eye = player.getEyePosition();
                        Vec3 look = player.getLookAngle().scale(len);
                        Vec3 end = eye.add(look);
                        AABB box = player.getBoundingBox().expandTowards(look).inflate(1.0);
                        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                            player, eye, end, box, e -> !e.isSpectator() && e != player, len * len
                        );
                        if (hit == null) {
                            ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.raycast.miss_entity", String.valueOf(len)).withStyle(ChatFormatting.YELLOW), false);
                            return 0;
                        }
                        var entity = hit.getEntity();
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans(
                            "world_inspect.command.raycast.hit_entity",
                            entity.getName().getString(),
                            BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(),
                            String.format(Locale.ROOT, "%.2f", entity.getX()),
                            String.format(Locale.ROOT, "%.2f", entity.getY()),
                            String.format(Locale.ROOT, "%.2f", entity.getZ()),
                            String.format(Locale.ROOT, "%.2f", eye.distanceTo(hit.getLocation()))
                        ).withStyle(ChatFormatting.GREEN), false);
                        return 1;
                    }))));
    }
}
