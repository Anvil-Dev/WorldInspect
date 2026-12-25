package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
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
            .requires(src -> PermissionHelper.canUse(src, WorldInspectServerRules.commandTrack))
            .then(Commands.argument("entity", EntityArgument.entity())
                .executes(ctx -> {
                    Entity entity = EntityArgument.getEntity(ctx, "entity");
                    if (!(entity instanceof Mob mob)) {
                        ctx.getSource().sendSuccess(() -> Component.literal(entity.getName().getString() + " is not a Mob with AI goals.")
                            .withStyle(ChatFormatting.YELLOW), false);
                        return 0;
                    }
                    String runningGoals = mob.goalSelector.getAvailableGoals().stream()
                        .filter(WrappedGoal::isRunning)
                        .map(g -> g.getGoal().getClass().getSimpleName() + "(p=" + g.getPriority() + ")")
                        .collect(Collectors.joining(", "));
                    String targetName = mob.getTarget() != null ? mob.getTarget().getName().getString() : "None";
                    Path path = mob.getNavigation().getPath();
                    String pathInfo = path != null
                        ? String.format("target=[%s], nodes=%d/%d, canReach=%s",
                            path.getTarget().toShortString(), path.getNextNodeIndex(), path.getNodeCount(), path.canReach())
                        : "None";

                    ctx.getSource().sendSuccess(() -> Component.literal("=== MobAI Track: " + mob.getName().getString() + " ===")
                        .withStyle(ChatFormatting.GOLD), false);
                    ctx.getSource().sendSuccess(() -> Component.literal("Running Goals: " + (runningGoals.isEmpty() ? "None" : runningGoals))
                        .withStyle(ChatFormatting.AQUA), false);
                    ctx.getSource().sendSuccess(() -> Component.literal("Target: " + targetName + " | Path: " + pathInfo)
                        .withStyle(ChatFormatting.GREEN), false);
                    return 1;
                })));
    }
}
