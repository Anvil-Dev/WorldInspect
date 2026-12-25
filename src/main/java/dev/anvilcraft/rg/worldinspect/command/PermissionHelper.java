package dev.anvilcraft.rg.worldinspect.command;

import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import org.jetbrains.annotations.NotNull;

public final class PermissionHelper {
    private PermissionHelper() {
    }

    public static boolean canUse(@NotNull CommandSourceStack source, @NotNull String ruleValue) {
        return switch (ruleValue) {
            case "true" -> true;
            case "ops" -> CommandPermissionLevels.LEVEL_GAMEMASTERS.check(source.permissions());
            default -> false;
        };
    }
}
