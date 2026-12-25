package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /distance from <pos> [to <pos>]} — spherical, cylindrical, and Manhattan distance calculator.
 */
public final class DistanceCommand {
    private static final Map<UUID, Vec3> SAVED_ORIGINS = new ConcurrentHashMap<>();

    private DistanceCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("distance")
            .requires(src -> PermissionHelper.canUse(src, WorldInspectServerRules.commandDistance))
            .then(Commands.literal("from")
                .then(Commands.argument("from", Vec3Argument.vec3())
                    .executes(ctx -> {
                        Vec3 from = Vec3Argument.getVec3(ctx, "from");
                        if (ctx.getSource().getEntity() != null) {
                            SAVED_ORIGINS.put(ctx.getSource().getEntity().getUUID(), from);
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal(
                            String.format("Origin set to (%.2f, %.2f, %.2f)", from.x, from.y, from.z)
                        ).withStyle(ChatFormatting.GREEN), false);
                        return 1;
                    })
                    .then(Commands.literal("to")
                        .then(Commands.argument("to", Vec3Argument.vec3())
                            .executes(ctx -> report(ctx.getSource(), Vec3Argument.getVec3(ctx, "from"), Vec3Argument.getVec3(ctx, "to")))))))
            .then(Commands.literal("to")
                .then(Commands.argument("to", Vec3Argument.vec3())
                    .executes(ctx -> {
                        Vec3 from = ctx.getSource().getEntity() != null
                            ? SAVED_ORIGINS.getOrDefault(ctx.getSource().getEntity().getUUID(), ctx.getSource().getPosition())
                            : ctx.getSource().getPosition();
                        return report(ctx.getSource(), from, Vec3Argument.getVec3(ctx, "to"));
                    }))));
    }

    private static int report(CommandSourceStack src, Vec3 a, Vec3 b) {
        double dx = Math.abs(b.x - a.x);
        double dy = Math.abs(b.y - a.y);
        double dz = Math.abs(b.z - a.z);
        double spherical = a.distanceTo(b);
        double cylindrical = Math.hypot(dx, dz);
        double manhattan = dx + dy + dz;

        src.sendSuccess(() -> Component.literal(String.format(
            "Distance (%.1f, %.1f, %.1f) -> (%.1f, %.1f, %.1f):", a.x, a.y, a.z, b.x, b.y, b.z
        )).withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> Component.literal(String.format("  Spherical: %.2f | Cylindrical: %.2f | Manhattan: %.2f",
            spherical, cylindrical, manhattan)).withStyle(ChatFormatting.AQUA), false);
        src.sendSuccess(() -> Component.literal("  [TP to Target]")
            .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.RunCommand(String.format("/tp @s %.2f %.2f %.2f", b.x, b.y, b.z)))), false);
        return 1;
    }
}
