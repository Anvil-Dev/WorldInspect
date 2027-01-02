package dev.anvilcraft.rg.worldinspect.command;

import com.mojang.brigadier.CommandDispatcher;
import dev.anvilcraft.rg.api.server.TranslationUtil;
import dev.anvilcraft.rg.worldinspect.WorldInspectServerRules;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * {@code /spawn mobcaps|list|entities|tracking|rates|test}.
 */
public final class SpawnCommand {
    private static boolean tracking = false;
    private static long trackingStartTick = 0L;
    private static int testTicksRemaining = 0;
    private static @Nullable CommandSourceStack testRequester;
    private static final Map<MobCategory, Integer> spawnedByCategory = new EnumMap<>(MobCategory.class);
    private static final Map<String, Integer> spawnedByType = new HashMap<>();

    private SpawnCommand() {
    }

    public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spawn")
            .requires(PermissionHelper.require(() -> WorldInspectServerRules.commandSpawn))
            .then(Commands.literal("mobcaps")
                .executes(ctx -> printMobcaps(ctx.getSource(), ctx.getSource().getLevel()))
                .then(Commands.argument("dim", DimensionArgument.dimension())
                    .executes(ctx -> printMobcaps(ctx.getSource(), DimensionArgument.getDimension(ctx, "dim")))))
            .then(Commands.literal("list")
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(ctx -> printSpawnList(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "pos")))))
            .then(Commands.literal("entities")
                .executes(ctx -> printEntities(ctx.getSource(), null))
                .then(Commands.argument("category", StringArgument.word())
                    .suggests(SuggestionProviders.serverOnly((server, ctx, builder) -> {
                        String rem = builder.getRemainingLowerCase();
                        for (MobCategory cat : MobCategory.values()) {
                            String name = cat.getName();
                            if (name.startsWith(rem)) {
                                builder.suggest(name);
                            }
                        }
                        return builder.buildFuture();
                    }))
                    .executes(ctx -> printEntities(ctx.getSource(), StringArgument.getString(ctx, "category")))))
            .then(Commands.literal("tracking")
                .executes(ctx -> printRates(ctx.getSource()))
                .then(Commands.literal("start").executes(ctx -> startTracking(ctx.getSource())))
                .then(Commands.literal("stop").executes(ctx -> stopTracking(ctx.getSource())))
                .then(Commands.literal("restart").executes(ctx -> startTracking(ctx.getSource()))))
            .then(Commands.literal("rates")
                .executes(ctx -> printRates(ctx.getSource())))
            .then(Commands.literal("test")
                .executes(ctx -> startTest(ctx.getSource(), 7200))
                .then(Commands.argument("ticks", IntegerArgument.integer(20, 72000))
                    .executes(ctx -> startTest(ctx.getSource(), IntegerArgument.getInteger(ctx, "ticks"))))));
    }

    public static void onEntityJoinLevel(@NotNull EntityJoinLevelEvent event) {
        if (!tracking || event.getLevel().isClientSide() || event.loadedFromDisk()) return;
        Entity entity = event.getEntity();
        MobCategory cat = entity.getType().getCategory();
        spawnedByCategory.merge(cat, 1, Integer::sum);
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        spawnedByType.merge(id, 1, Integer::sum);
    }

    public static void onServerTick(@NotNull ServerTickEvent.Post event) {
        if (testTicksRemaining > 0) {
            testTicksRemaining--;
            if (testTicksRemaining == 0 && testRequester != null) {
                printRates(testRequester);
                tracking = false;
                testRequester = null;
            }
        }
    }

    public static void onServerStopped(@NotNull ServerStoppedEvent event) {
        tracking = false;
        trackingStartTick = 0L;
        testTicksRemaining = 0;
        testRequester = null;
        spawnedByCategory.clear();
        spawnedByType.clear();
    }

    private static int printMobcaps(CommandSourceStack src, ServerLevel level) {
        NaturalSpawner.SpawnState state = level.getChunkSource().getLastSpawnState();
        if (state == null) {
            src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.no_state").withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        int chunks = state.getSpawnableChunkCount();
        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.spawn.mobcaps.header",
            level.dimension().identifier().toString(),
            String.valueOf(chunks)
        ).withStyle(ChatFormatting.GOLD), false);
        for (MobCategory cat : MobCategory.values()) {
            if (cat == MobCategory.MISC) continue;
            int count = state.getMobCategoryCounts().getInt(cat);
            int cap = cat.getMaxInstancesPerChunk() * chunks / 289;
            src.sendSuccess(() -> TranslationUtil.trans(
                "world_inspect.command.spawn.mobcaps.entry",
                cat.getName(),
                String.valueOf(count),
                String.valueOf(cap)
            ).withStyle(count >= cap ? ChatFormatting.RED : ChatFormatting.GREEN), false);
        }
        return 1;
    }

    private static int printSpawnList(CommandSourceStack src, BlockPos pos) {
        ServerLevel level = src.getLevel();
        var generator = level.getChunkSource().getGenerator();
        src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.list.header", pos.toShortString()).withStyle(ChatFormatting.GOLD), false);
        for (MobCategory cat : MobCategory.values()) {
            var mobs = generator.getMobsAt(level, level.structureManager(), cat, pos);
            if (mobs.isEmpty()) continue;
            StringBuilder sb = new StringBuilder();
            boolean first = true;
            for (var weighted : mobs.unwrap()) {
                if (!first) sb.append(", ");
                first = false;
                sb.append(BuiltInRegistries.ENTITY_TYPE.getKey(weighted.value().type()).getPath())
                    .append("(w=").append(weighted.weight()).append(")");
            }
            src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.list.entry", cat.getName(), sb.toString()).withStyle(ChatFormatting.WHITE), false);
        }
        return 1;
    }

    private static int printEntities(CommandSourceStack src, @Nullable String categoryFilter) {
        ServerLevel level = src.getLevel();
        Map<String, Integer> counts = new HashMap<>();
        int total = 0;
        for (Entity e : level.getAllEntities()) {
            if (categoryFilter != null && !e.getType().getCategory().getName().equalsIgnoreCase(categoryFilter)) {
                continue;
            }
            counts.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
            total++;
        }
        final int totalFinal = total;
        src.sendSuccess(() -> (categoryFilter == null
            ? TranslationUtil.trans("world_inspect.command.spawn.entities.header_all", String.valueOf(totalFinal))
            : TranslationUtil.trans("world_inspect.command.spawn.entities.header", categoryFilter, String.valueOf(totalFinal)))
            .withStyle(ChatFormatting.GOLD), false);
        counts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
            .limit(15)
            .forEach(e -> src.sendSuccess(() -> Component.literal("  " + e.getKey() + ": " + e.getValue()).withStyle(ChatFormatting.AQUA), false));
        return total;
    }

    private static int startTracking(CommandSourceStack src) {
        tracking = true;
        trackingStartTick = src.getServer().getTickCount();
        spawnedByCategory.clear();
        spawnedByType.clear();
        src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.tracking.started").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int stopTracking(CommandSourceStack src) {
        printRates(src);
        tracking = false;
        src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.tracking.stopped").withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int startTest(CommandSourceStack src, int ticks) {
        startTracking(src);
        testTicksRemaining = ticks;
        testRequester = src;
        src.sendSuccess(() -> TranslationUtil.trans("world_inspect.command.spawn.test.started", String.valueOf(ticks)).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int printRates(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        long elapsedTicks = Math.max(1L, server.getTickCount() - trackingStartTick);
        double hours = elapsedTicks / 72000.0;
        src.sendSuccess(() -> TranslationUtil.trans(
            "world_inspect.command.spawn.rates.header",
            String.valueOf(elapsedTicks),
            String.format(Locale.ROOT, "%.2f", elapsedTicks / 20.0)
        ).withStyle(ChatFormatting.GOLD), false);
        for (Map.Entry<MobCategory, Integer> e : spawnedByCategory.entrySet()) {
            double perHour = e.getValue() / Math.max(1e-6, hours);
            src.sendSuccess(() -> TranslationUtil.trans(
                "world_inspect.command.spawn.rates.category",
                e.getKey().getName(),
                String.valueOf(e.getValue()),
                String.format(Locale.ROOT, "%.0f", perHour)
            ).withStyle(ChatFormatting.GREEN), false);
        }
        spawnedByType.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
            .limit(10)
            .forEach(e -> {
                double perHour = e.getValue() / Math.max(1e-6, hours);
                src.sendSuccess(() -> TranslationUtil.trans(
                    "world_inspect.command.spawn.rates.entity",
                    e.getKey(),
                    String.valueOf(e.getValue()),
                    String.format(Locale.ROOT, "%.0f", perHour)
                ).withStyle(ChatFormatting.GRAY), false);
            });
        return 1;
    }
}
