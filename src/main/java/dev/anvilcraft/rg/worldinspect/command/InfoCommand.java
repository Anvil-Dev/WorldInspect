package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * {@code /info block <pos>} and {@code /info entity <targets>}.
 */
public final class InfoCommand {
    private InfoCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("info")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandInfo))
            .then(Commands.literal("block")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> {
                        BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "pos");
                        for (Component line : buildBlockInfo(ctx.getSource().getLevel(), pos)) {
                            ctx.getSource().sendSuccess(() -> line, false);
                        }
                        return 1;
                    })))
            .then(Commands.literal("entity")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .executes(ctx -> {
                        Collection<? extends Entity> targets = EntityArgument.getEntities(ctx, "targets");
                        for (Entity entity : targets) {
                            for (Component line : buildEntityInfo(entity)) {
                                ctx.getSource().sendSuccess(() -> line, false);
                            }
                        }
                        return targets.size();
                    }))));
    }

    public static @NotNull List<Component> buildBlockInfo(@NotNull ServerLevel level, @NotNull BlockPos pos) {
        List<Component> lines = new ArrayList<>();
        BlockState state = level.getBlockState(pos);
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        lines.add(TranslationUtil.trans("world_inspect.command.info.block.header", pos.toShortString()).withStyle(ChatFormatting.GOLD));
        lines.add(TranslationUtil.trans("world_inspect.command.info.block.id", blockId).withStyle(ChatFormatting.AQUA));

        if (!state.getProperties().isEmpty()) {
            StringBuilder props = new StringBuilder();
            for (Property<?> prop : state.getProperties()) {
                if (!props.isEmpty()) props.append(", ");
                props.append(prop.getName()).append('=').append(state.getValue(prop));
            }
            lines.add(TranslationUtil.trans("world_inspect.command.info.block.properties", props.toString()).withStyle(ChatFormatting.GRAY));
        }

        int blockLight = level.getBrightness(LightLayer.BLOCK, pos);
        int skyLight = level.getBrightness(LightLayer.SKY, pos);
        int signal = level.getBestNeighborSignal(pos);
        String biome = level.getBiome(pos).unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
        float hardness = state.getDestroySpeed(level, pos);
        float blast = state.getBlock().getExplosionResistance();

        lines.add(TranslationUtil.trans(
            "world_inspect.command.info.block.light_power",
            String.valueOf(blockLight),
            String.valueOf(skyLight),
            String.valueOf(signal)
        ).withStyle(ChatFormatting.WHITE));
        lines.add(TranslationUtil.trans(
            "world_inspect.command.info.block.stats",
            String.format(Locale.ROOT, "%.2f", hardness),
            String.format(Locale.ROOT, "%.2f", blast),
            biome
        ).withStyle(ChatFormatting.WHITE));

        BlockEntity be = level.getBlockEntity(pos);
        if (be != null) {
            String nbt = be.saveWithoutMetadata(level.registryAccess()).toString();
            if (nbt.length() > 300) nbt = nbt.substring(0, 300) + "...";
            lines.add(TranslationUtil.trans("world_inspect.command.info.block.nbt", nbt).withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    public static @NotNull List<Component> buildEntityInfo(@NotNull Entity entity) {
        List<Component> lines = new ArrayList<>();
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        Vec3 pos = entity.position();
        Vec3 vel = entity.getDeltaMovement();
        lines.add(TranslationUtil.trans("world_inspect.command.info.entity.header", entity.getName().getString()).withStyle(ChatFormatting.GOLD));
        lines.add(TranslationUtil.trans("world_inspect.command.info.entity.type", id, entity.getUUID().toString()).withStyle(ChatFormatting.AQUA));
        lines.add(TranslationUtil.trans(
            "world_inspect.command.info.entity.pos_motion",
            String.format(Locale.ROOT, "%.2f", pos.x),
            String.format(Locale.ROOT, "%.2f", pos.y),
            String.format(Locale.ROOT, "%.2f", pos.z),
            String.format(Locale.ROOT, "%.3f", vel.x),
            String.format(Locale.ROOT, "%.3f", vel.y),
            String.format(Locale.ROOT, "%.3f", vel.z)
        ).withStyle(ChatFormatting.WHITE));
        lines.add(TranslationUtil.trans(
            "world_inspect.command.info.entity.state",
            String.format(Locale.ROOT, "%.1f", entity.getYRot()),
            String.format(Locale.ROOT, "%.1f", entity.getXRot()),
            String.valueOf(entity.onGround()),
            String.valueOf(entity.tickCount)
        ).withStyle(ChatFormatting.GRAY));
        if (entity instanceof LivingEntity living) {
            lines.add(TranslationUtil.trans(
                "world_inspect.command.info.entity.health",
                String.format(Locale.ROOT, "%.1f", living.getHealth()),
                String.format(Locale.ROOT, "%.1f", living.getMaxHealth()),
                String.valueOf(living.getArmorValue())
            ).withStyle(ChatFormatting.GREEN));
            if (!living.getActiveEffects().isEmpty()) {
                StringBuilder eff = new StringBuilder();
                for (MobEffectInstance inst : living.getActiveEffects()) {
                    if (!eff.isEmpty()) eff.append(", ");
                    eff.append(inst.getDescriptionId()).append(" (").append(inst.getDuration() / 20).append("s)");
                }
                lines.add(TranslationUtil.trans("world_inspect.command.info.entity.effects", eff.toString()).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        return lines;
    }
}
