package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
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
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandDistance))
            .then(Commands.literal("from")
                .then(Commands.argument("from", Vec3Argument.vec3())
                    .executes(ctx -> {
                        Vec3 from = Vec3Argument.getVec3(ctx, "from");
                        if (ctx.getSource().getEntity() != null) {
                            SAVED_ORIGINS.put(ctx.getSource().getEntity().getUUID(), from);
                        }
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans(
                            "world_inspect.command.distance.origin_set",
                            String.format(Locale.ROOT, "%.2f", from.x),
                            String.format(Locale.ROOT, "%.2f", from.y),
                            String.format(Locale.ROOT, "%.2f", from.z)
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

        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.distance.header",
            String.format(Locale.ROOT, "%.1f", a.x),
            String.format(Locale.ROOT, "%.1f", a.y),
            String.format(Locale.ROOT, "%.1f", a.z),
            String.format(Locale.ROOT, "%.1f", b.x),
            String.format(Locale.ROOT, "%.1f", b.y),
            String.format(Locale.ROOT, "%.1f", b.z)
        ).withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.distance.values",
            String.format(Locale.ROOT, "%.2f", spherical),
            String.format(Locale.ROOT, "%.2f", cylindrical),
            String.format(Locale.ROOT, "%.2f", manhattan)
        ).withStyle(ChatFormatting.AQUA), false);
        src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.distance.tp_target")
            .withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.RunCommand(String.format(Locale.ROOT, "/tp @s %.2f %.2f %.2f", b.x, b.y, b.z)))), false);
        return 1;
    }
}
