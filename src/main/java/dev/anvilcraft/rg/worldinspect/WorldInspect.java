package dev.anvilcraft.rg.worldinspect;

import com.mojang.logging.LogUtils;
import dev.anvilcraft.rg.worldinspect.command.DistanceCommand;
import dev.anvilcraft.rg.worldinspect.command.DrawCommand;
import dev.anvilcraft.rg.worldinspect.command.InfoCommand;
import dev.anvilcraft.rg.worldinspect.command.ManipulateCommand;
import dev.anvilcraft.rg.worldinspect.command.PerimeterInfoCommand;
import dev.anvilcraft.rg.worldinspect.command.RaidCommand;
import dev.anvilcraft.rg.worldinspect.command.RaycastCommand;
import dev.anvilcraft.rg.worldinspect.command.SpawnCommand;
import dev.anvilcraft.rg.worldinspect.command.TrackCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

@Mod(WorldInspect.MODID)
public class WorldInspect {
    public static final String MODID = "world_inspect";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WorldInspect(@SuppressWarnings("unused") @NotNull IEventBus modEventBus, @SuppressWarnings("unused") @NotNull ModContainer modContainer) {
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(SpawnCommand::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(SpawnCommand::onServerTick);
        NeoForge.EVENT_BUS.addListener(SpawnCommand::onServerStopped);
        NeoForge.EVENT_BUS.addListener(RaidCommand::onServerTick);
        NeoForge.EVENT_BUS.addListener(RaidCommand::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(RaidCommand::onServerStopped);
    }

    private void onRegisterCommands(@NotNull RegisterCommandsEvent event) {
        var dispatcher = event.getDispatcher();
        var buildContext = event.getBuildContext();
        InfoCommand.register(dispatcher);
        SpawnCommand.register(dispatcher);
        PerimeterInfoCommand.register(dispatcher);
        DistanceCommand.register(dispatcher);
        DrawCommand.register(dispatcher, buildContext);
        RaycastCommand.register(dispatcher);
        RaidCommand.register(dispatcher);
        ManipulateCommand.register(dispatcher);
        TrackCommand.register(dispatcher);
    }

    private void onRightClickBlock(@NotNull PlayerInteractEvent.RightClickBlock event) {
        if (!WorldInspectServerRules.carpets) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!event.getItemStack().is(ItemTags.WOOL_CARPETS)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        for (Component line : InfoCommand.buildBlockInfo(level, event.getPos())) {
            player.sendSystemMessage(line);
        }
        event.setCanceled(true);
    }

    public static @NotNull Identifier id(@NotNull String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
