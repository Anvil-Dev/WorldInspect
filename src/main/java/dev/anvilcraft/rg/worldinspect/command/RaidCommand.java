package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.raid.Raid;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /raid list|tracking} — TIS active raid status and tracking.
 */
public final class RaidCommand {
    private static boolean tracking = false;
    private static @Nullable CommandSourceStack trackerSource;
    private static int tickCounter = 0;

    private RaidCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("raid")
            .requires(src -> PermissionHelper.canUse(src, WorldInspectServerRules.commandRaid))
            .then(Commands.literal("list")
                .executes(ctx -> listNearbyRaid(ctx.getSource())))
            .then(Commands.literal("tracking")
                .executes(ctx -> {
                    tracking = !tracking;
                    trackerSource = tracking ? ctx.getSource() : null;
                    ctx.getSource().sendSuccess(() -> Component.literal("Raid tracking: " + (tracking ? "ON" : "OFF"))
                        .withStyle(tracking ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
                    return 1;
                })));
    }

    public static void onServerTick(@NotNull ServerTickEvent.Post event) {
        if (!tracking || trackerSource == null) return;
        tickCounter++;
        if (tickCounter % 100 == 0) {
            listNearbyRaid(trackerSource);
        }
    }

    private static int listNearbyRaid(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos pos = BlockPos.containing(src.getPosition());
        Raid raid = level.getRaidAt(pos);
        if (raid == null) {
            raid = level.getRaids().getNearbyRaid(pos, 16384);
        }
        if (raid == null) {
            src.sendSuccess(() -> Component.literal("No active raids found nearby.").withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        final Raid r = raid;
        src.sendSuccess(() -> Component.literal(String.format(
            "Raid @ [%s] | Active=%s | Wave=%d/%d | Raiders=%d | BadOmen=%d",
            r.getCenter().toShortString(),
            r.isActive(),
            r.getGroupsSpawned(),
            r.getNumGroups(level.getDifficulty()),
            r.getTotalRaidersAlive(),
            r.getRaidOmenLevel()
        )).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
