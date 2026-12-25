package dev.anvilcraft.rg.worldinspect.command;

import dev.anvilcraft.rg.api.RGValidator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionProviderCheck;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public final class PermissionHelper {
    private PermissionHelper() {
    }

    public static @NotNull PermissionProviderCheck<CommandSourceStack> require(@NotNull Supplier<String> ruleSupplier) {
        return RGValidator.CommandRuleValidator.requirePermission(ruleSupplier);
    }
}
