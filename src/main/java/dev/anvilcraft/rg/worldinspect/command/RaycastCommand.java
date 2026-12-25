package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

/**
 * {@code /raycast block|entity <length>} — TIS raycast inspection from player eye position.
 */
public final class RaycastCommand {
    private RaycastCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("raycast")
            .requires(src -> PermissionHelper.canUse(src, WorldInspectServerRules.commandRaycast))
            .then(Commands.literal("block")
                .then(Commands.argument("length", DoubleArgumentType.doubleArg(1.0, 256.0))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        double len = DoubleArgumentType.getDouble(ctx, "length");
                        Vec3 eye = player.getEyePosition();
                        Vec3 end = eye.add(player.getLookAngle().scale(len));
                        BlockHitResult hit = ctx.getSource().getLevel().clip(new ClipContext(
                            eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player
                        ));
                        if (hit.getType() == HitResult.Type.MISS) {
                            ctx.getSource().sendSuccess(() -> Component.literal("Raycast missed (no block within " + len + "m).").withStyle(ChatFormatting.YELLOW), false);
                            return 0;
                        }
                        var pos = hit.getBlockPos();
                        var state = ctx.getSource().getLevel().getBlockState(pos);
                        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
                        ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "Hit Block: %s at [%s] face=%s (dist=%.2f)",
                            id, pos.toShortString(), hit.getDirection().getName(), eye.distanceTo(hit.getLocation())
                        )).withStyle(ChatFormatting.AQUA), false);
                        return 1;
                    })))
            .then(Commands.literal("entity")
                .then(Commands.argument("length", DoubleArgumentType.doubleArg(1.0, 256.0))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        double len = DoubleArgumentType.getDouble(ctx, "length");
                        Vec3 eye = player.getEyePosition();
                        Vec3 look = player.getLookAngle().scale(len);
                        Vec3 end = eye.add(look);
                        AABB box = player.getBoundingBox().expandTowards(look).inflate(1.0);
                        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                            player, eye, end, box, e -> !e.isSpectator() && e != player, len * len
                        );
                        if (hit == null) {
                            ctx.getSource().sendSuccess(() -> Component.literal("Raycast missed (no entity within " + len + "m).").withStyle(ChatFormatting.YELLOW), false);
                            return 0;
                        }
                        var entity = hit.getEntity();
                        ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "Hit Entity: %s (%s) at (%.2f, %.2f, %.2f) dist=%.2f",
                            entity.getName().getString(),
                            BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()),
                            entity.getX(), entity.getY(), entity.getZ(),
                            eye.distanceTo(hit.getLocation())
                        )).withStyle(ChatFormatting.GREEN), false);
                        return 1;
                    }))));
    }
}
