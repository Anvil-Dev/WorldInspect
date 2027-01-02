package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.NotNull;

import java.util.stream.Collectors;

/**
 * {@code /track <entity>} — MobAI goal, target, and navigation path inspection.
 */
public final class TrackCommand {
    private TrackCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("track")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandTrack))
            .then(Commands.argument("entity", EntityArgument.entity())
                .executes(ctx -> {
                    Entity entity = EntityArgument.getEntity(ctx, "entity");
                    if (!(entity instanceof Mob mob)) {
                        ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.track.not_mob", entity.getName().getString())
                            .withStyle(ChatFormatting.YELLOW), false);
                        return 0;
                    }
                    String runningGoals = mob.goalSelector.getAvailableGoals().stream()
                        .filter(WrappedGoal::isRunning)
                        .map(g -> g.getGoal().getClass().getSimpleName() + "(p=" + g.getPriority() + ")")
                        .collect(Collectors.joining(", "));
                    Component none = TranslationUtil.trans("world_inspect.command.track.none");
                    Component targetName = mob.getTarget() != null ? Component.literal(mob.getTarget().getName().getString()) : none;
                    Path path = mob.getNavigation().getPath();
                    Component pathInfo = path != null
                        ? TranslationUtil.trans(
                            "world_inspect.command.track.path_info",
                            path.getTarget().toShortString(),
                            String.valueOf(path.getNextNodeIndex()),
                            String.valueOf(path.getNodeCount()),
                            String.valueOf(path.canReach())
                        )
                        : none;

                    ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.track.header", mob.getName().getString())
                        .withStyle(ChatFormatting.GOLD), false);
                    ctx.getSource().sendSuccess(() -> TranslationUtil.trans(
                        "world_inspect.command.track.goals",
                        runningGoals.isEmpty() ? none : Component.literal(runningGoals)
                    ).withStyle(ChatFormatting.AQUA), false);
                    ctx.getSource().sendSuccess(() -> TranslationUtil.trans("world_inspect.command.track.target_path", targetName, pathInfo)
                        .withStyle(ChatFormatting.GREEN), false);
                    return 1;
                })));
    }
}
