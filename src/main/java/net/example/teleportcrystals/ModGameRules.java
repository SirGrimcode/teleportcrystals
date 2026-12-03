package net.example.teleportcrystals;

import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/**
 * Experimental-feature switches. Mods can't add entries to Minecraft's own "Experiments"
 * screen (that runs on feature flags only Mojang defines), so the Spacial Lizard is
 * toggled with a custom game rule instead. It appears in the "Edit Game Rules" screen
 * when creating a world (Miscellaneous category), and can be changed later with
 * /gamerule teleportcrystals:spacial_lizards true|false
 */
public final class ModGameRules {
    private ModGameRules() {}

    /** Off by default. When off, Spacial Lizards remove themselves as soon as they exist. */
    public static final GameRule<Boolean> SPACIAL_LIZARDS = GameRuleBuilder
            .forBoolean(false)
            .category(GameRuleCategory.MISC)
            .buildAndRegister(Identifier.fromNamespaceAndPath(TeleportCrystalsMod.MOD_ID, "spacial_lizards"));

    /** Touching this method makes sure the rule above gets registered during mod init. */
    public static void init() {
    }
}
