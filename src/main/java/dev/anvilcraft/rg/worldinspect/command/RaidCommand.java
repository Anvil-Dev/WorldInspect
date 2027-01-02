package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.raid.Raid;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code /raid list|tracking} — TIS active raid status and per-player tracking.
 */
public final class RaidCommand {
    private static final Set<UUID> SUBSCRIBERS = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;

    private RaidCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("raid")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandRaid))
            .then(Commands.literal("list")
                .executes(ctx -> listNearbyRaid(ctx.getSource())))
            .then(Commands.literal("tracking")
                .executes(ctx -> {
                    CommandSourceStack src = ctx.getSource();
                    ServerPlayer player = src.getPlayer();
                    if (player == null) {
                        src.sendFailure(TranslationUtil.trans("world_inspect.command.raid.player_only"));
                        return 0;
                    }
                    UUID id = player.getUUID();
                    boolean enabled = SUBSCRIBERS.add(id);
                    if (!enabled) {
                        SUBSCRIBERS.remove(id);
                    }
                    src.sendSuccess(() -> TranslationUtil.trans(
                        enabled ? "world_inspect.command.raid.tracking_on" : "world_inspect.command.raid.tracking_off"
                    ).withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
                    return 1;
                })));
    }

    public static void onServerTick(@NotNull ServerTickEvent.Post event) {
        if (SUBSCRIBERS.isEmpty()) return;
        tickCounter++;
        if (tickCounter % 100 != 0) return;

        MinecraftServer server = event.getServer();
        for (UUID uuid : SUBSCRIBERS) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                listNearbyRaid(player.createCommandSourceStack());
            }
        }
    }

    public static void onPlayerLoggedOut(@NotNull PlayerEvent.PlayerLoggedOutEvent event) {
        SUBSCRIBERS.remove(event.getEntity().getUUID());
    }

    public static void onServerStopped(@NotNull ServerStoppedEvent event) {
        SUBSCRIBERS.clear();
        tickCounter = 0;
    }

    private static int listNearbyRaid(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        BlockPos pos = BlockPos.containing(src.getPosition());
        Raid raid = level.getRaidAt(pos);
        if (raid == null) {
            raid = level.getRaids().getNearbyRaid(pos, 16384);
        }
        if (raid == null) {
            src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.raid.none").withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        final Raid r = raid;
        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.raid.entry",
            r.getCenter().toShortString(),
            String.valueOf(r.isActive()),
            String.valueOf(r.getGroupsSpawned()),
            String.valueOf(r.getNumGroups(level.getDifficulty())),
            String.valueOf(r.getTotalRaidersAlive()),
            String.valueOf(r.getRaidOmenLevel())
        ).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
