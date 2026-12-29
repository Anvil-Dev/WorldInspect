package dev.anvilcraft.rg.worldinspect;

import dev.anvilcraft.rg.api.RGEnvironment;
import dev.anvilcraft.rg.api.Rule;
import dev.anvilcraft.rg.api.server.RGServerRules;

@RGServerRules(value = WorldInspect.MODID, languages = {"zh_cn", "en_us"})
public class WorldInspectServerRules {
    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandInfo = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandSpawn = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandPerimeterInfo = "ops";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandDistance = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandDraw = "ops";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandRaycast = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandRaid = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandManipulate = "ops";

    @Rule(env = RGEnvironment.SERVER, categories = {"command"}, onlyAllowed = true, allowed = {"true", "ops", "false"})
    public static String commandTrack = "true";

    @Rule(env = RGEnvironment.SERVER, categories = {"feature"})
    public static boolean carpets = false;
}
