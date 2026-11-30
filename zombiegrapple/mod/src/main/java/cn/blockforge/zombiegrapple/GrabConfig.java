package cn.blockforge.zombiegrapple;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;

/** Defines grapple settings saved in config/zombiegrapple-common.toml. */
public final class GrabConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final List<String> DEFAULT_MOBS = List.of(
            "minecraft:zombie", "minecraft:drowned", "minecraft:zombie_villager");

    static {
        BUILDER.comment("Grapple and struggle settings.",
                        "Tap movement keys while shaking the mouse to fill the escape meter.")
                .push("grab");
    }

    public static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Set to false to disable grapples.")
            .define("grabEnabled", true);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOBS = BUILDER
            .comment("Entity IDs that can grapple players. Defaults to zombies, drowned, and zombie villagers. An empty list restores the defaults.")
            .defineListAllowEmpty(List.of("grabMobs"), DEFAULT_MOBS, o -> o instanceof String);

    public static final ForgeConfigSpec.DoubleValue CHANCE = BUILDER
            .comment("Chance of a grapple when an eligible mob hits a player. 0.25 means 25%.")
            .defineInRange("grabChance", 0.25D, 0.0D, 1.0D);

    public static final ForgeConfigSpec.IntValue COOLDOWN_SECONDS = BUILDER
            .comment("Seconds before a player can be grabbed again after a grapple ends.")
            .defineInRange("grabCooldownSeconds", 8, 0, 600);

    public static final ForgeConfigSpec.BooleanValue IGNORE_CREATIVE = BUILDER
            .comment("If true, creative players cannot be grabbed.")
            .define("grabIgnoreCreativePlayers", true);

    public static final ForgeConfigSpec.BooleanValue GRAB_INVULNERABLE = BUILDER
            .comment("If true, players are immune to other damage until the grapple ends.",
                    "This includes attacks, explosions, fire, and falls.",
                    "Set to false to allow damage during a grapple.")
            .define("grabInvulnerable", true);

    public static final ForgeConfigSpec.IntValue STRUGGLE_DRAIN_SECONDS = BUILDER
            .comment("Base seconds for the escape meter to drain from full to empty. Lower values increase difficulty.")
            .defineInRange("struggleDrainSeconds", 4, 1, 120);

    public static final ForgeConfigSpec.DoubleValue STRUGGLE_LATE_MULTIPLIER = BUILDER
            .comment("The meter drains faster as the player gets closer to escaping.",
                    "1.7 means 70% faster at full progress. 1.0 keeps the drain rate constant.")
            .defineInRange("struggleLateMultiplier", 1.7D, 1.0D, 5.0D);

    public static final ForgeConfigSpec.IntValue STRUGGLE_START_PERCENT = BUILDER
            .comment("Escape meter percentage when the grapple starts.")
            .defineInRange("struggleStartPercent", 40, 1, 99);

    public static final ForgeConfigSpec.IntValue STRUGGLE_PRESS_GAIN_PERCENT = BUILDER
            .comment("Percentage points gained per valid movement key tap combined with mouse movement.")
            .defineInRange("strugglePressGainPercent", 7, 1, 100);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> MOB_STRUGGLE_SECONDS = BUILDER
            .comment("Per-mob drain time overrides. Format: entity_id|seconds, for example minecraft:zombie|2.",
                    "Unlisted mobs use struggleDrainSeconds.")
            .defineList("mobStruggleSeconds", List.of("minecraft:zombie|3.5",
                    "minecraft:drowned|4", "minecraft:zombie_villager|4"),
                    o -> o instanceof String);

    public static final ForgeConfigSpec.DoubleValue FAIL_EFFECT_CHANCE = BUILDER
            .comment("Overall chance of applying the failure effect list. 0 disables it, while 1 always checks the list.")
            .defineInRange("grabFailEffectChance", 1.0D, 0.0D, 1.0D);

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> FAIL_EFFECTS = BUILDER
            .comment("Effects applied on failure. Entry format: effect_id|amplifier|seconds|chance.",
                    "Example: minecraft:slowness|1|6|50% gives Slowness II for 6 seconds with a 50% chance.",
                    "Omit the chance for 100%, or use [] to disable all failure effects.")
            .defineList("grabFailEffects", Arrays.asList("minecraft:slowness|1|6"), o -> o instanceof String);

    public static final ForgeConfigSpec.DoubleValue FAIL_EXTRA_DAMAGE = BUILDER
            .comment("Extra damage on failure in health points (2 points per heart). 0 disables it.")
            .defineInRange("grabFailExtraDamage", 0.0D, 0.0D, 100.0D);

    static {
        BUILDER.pop()
                .comment("================================================================================",
                        "Grapple outcomes and interface.",
                        "Configure the counterattack, mob freeze, and visual effects.",
                        "================================================================================")
                .push("shared");
    }

    public static final ForgeConfigSpec.DoubleValue COUNTER_DAMAGE_MULTIPLIER = BUILDER
            .comment("Bonus damage on your next melee hit is the incoming damage multiplied by this value.",
                    "Applies to unarmed and weapon hits. 0 disables the counterattack charge.")
            .defineInRange("counterDamageMultiplier", 1.5D, 0.0D, 20.0D);

    public static final ForgeConfigSpec.DoubleValue COUNTER_MIN_DAMAGE = BUILDER
            .comment("Minimum counterattack bonus in health points (2 points per heart).")
            .defineInRange("counterMinDamage", 2.0D, 0.0D, 100.0D);

    public static final ForgeConfigSpec.IntValue COUNTER_HOLD_SECONDS = BUILDER
            .comment("Seconds before an unused counterattack charge expires.")
            .defineInRange("counterHoldSeconds", 8, 1, 120);

    public static final ForgeConfigSpec.IntValue SUCCESS_FREEZE_SECONDS = BUILDER
            .comment("Seconds the attacker stays frozen after you escape. 0 disables the freeze.")
            .defineInRange("successFreezeSeconds", 3, 0, 30);

    public static final ForgeConfigSpec.BooleanValue SHOW_HINTS = BUILDER
            .comment("Show short combat messages above the hotbar.")
            .define("showBattleHints", false);

    public static final ForgeConfigSpec.DoubleValue HUD_DRIFT = BUILDER
            .comment("Amount of movement in the escape interface. 0 disables drift.")
            .defineInRange("hudDrift", 1.0D, 0.0D, 3.0D);

    public static final ForgeConfigSpec.BooleanValue CINEMATIC_EFFECT = BUILDER
            .comment("Enable the grapple camera zoom, screen darkening, and impact effects.")
            .define("cinematicEffect", true);

    static {
        BUILDER.pop();
    }

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private GrabConfig() {
    }

    public static boolean enabled() {
        try {
            return ENABLED.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean grabInvulnerable() {
        try {
            return GRAB_INVULNERABLE.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static double chance() {
        try {
            return CHANCE.get();
        } catch (Throwable ignored) {
            return 0.25D;
        }
    }

    public static int struggleDrainTicks(ResourceLocation typeId) {
        return Math.max(20, (int) Math.round(struggleDrainSeconds(typeId) * 20.0D));
    }

    private static double struggleDrainSeconds(ResourceLocation typeId) {
        try {
            List<? extends String> list = MOB_STRUGGLE_SECONDS.get();
            if (list != null && typeId != null) {
                String key = typeId.toString();
                for (String line : list) {
                    double parsed = parseMobSeconds(line, key);
                    if (!Double.isNaN(parsed)) {
                        return Math.max(1.0D, Math.min(120.0D, parsed));
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            return Math.max(1, Math.min(120, STRUGGLE_DRAIN_SECONDS.get()));
        } catch (Throwable ignored) {
            return 4.0D;
        }
    }

    private static double parseMobSeconds(String line, String key) {
        if (line == null) {
            return Double.NaN;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length < 2) {
            return Double.NaN;
        }
        if (!parts[0].trim().equalsIgnoreCase(key)) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(parts[1].trim());
        } catch (NumberFormatException ignored) {
            return Double.NaN;
        }
    }

    public static double struggleLateMultiplier() {
        try {
            return Math.max(1.0D, Math.min(5.0D, STRUGGLE_LATE_MULTIPLIER.get()));
        } catch (Throwable ignored) {
            return 1.7D;
        }
    }

    public static double struggleStartProgress() {
        int percent;
        try {
            percent = STRUGGLE_START_PERCENT.get();
        } catch (Throwable ignored) {
            percent = 40;
        }
        return Math.max(0.01D, Math.min(0.99D, percent / 100.0D));
    }

    public static double strugglePressGain() {
        int percent;
        try {
            percent = STRUGGLE_PRESS_GAIN_PERCENT.get();
        } catch (Throwable ignored) {
            percent = 7;
        }
        return Math.max(0.01D, Math.min(1.0D, percent / 100.0D));
    }

    public static double counterMultiplier() {
        try {
            return Math.max(0.0D, COUNTER_DAMAGE_MULTIPLIER.get());
        } catch (Throwable ignored) {
            return 1.5D;
        }
    }

    public static double counterMinDamage() {
        try {
            return Math.max(0.0D, COUNTER_MIN_DAMAGE.get());
        } catch (Throwable ignored) {
            return 2.0D;
        }
    }

    public static int counterHoldTicks() {
        int seconds;
        try {
            seconds = COUNTER_HOLD_SECONDS.get();
        } catch (Throwable ignored) {
            seconds = 8;
        }
        return Math.max(1, seconds) * 20;
    }

    public static double failExtraDamage() {
        try {
            return Math.max(0.0D, FAIL_EXTRA_DAMAGE.get());
        } catch (Throwable ignored) {
            return 0.0D;
        }
    }

    public static int cooldownTicks() {
        int seconds;
        try {
            seconds = COOLDOWN_SECONDS.get();
        } catch (Throwable ignored) {
            seconds = 8;
        }
        return Math.max(0, seconds * 20);
    }

    public static int successFreezeTicks() {
        int seconds;
        try {
            seconds = SUCCESS_FREEZE_SECONDS.get();
        } catch (Throwable ignored) {
            seconds = 3;
        }
        return Math.max(0, seconds) * 20;
    }

    public static boolean ignoreCreative() {
        try {
            return IGNORE_CREATIVE.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static List<? extends String> mobs() {
        try {
            List<? extends String> list = MOBS.get();
            if (list != null && !list.isEmpty()) {
                return list;
            }
        } catch (Throwable ignored) {
        }
        return DEFAULT_MOBS;
    }

    public record EffectEntry(ResourceLocation id, int amplifier, int ticks, double chance) {
    }

    private static final String DEFAULT_EFFECT_LINE = "minecraft:slowness|1|6";
    private static final int DEFAULT_EFFECT_SECONDS = 6;

    public static double failEffectChance() {
        try {
            return FAIL_EFFECT_CHANCE.get();
        } catch (Throwable ignored) {
            return 1.0D;
        }
    }

    public static List<EffectEntry> failEffects() {
        List<? extends String> raw;
        try {
            raw = FAIL_EFFECTS.get();
        } catch (Throwable ignored) {

            raw = Arrays.asList(DEFAULT_EFFECT_LINE);
        }
        return parseEffects(raw);
    }

    public static boolean cinematicEffect() {
        try {
            return CINEMATIC_EFFECT.get();
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean showHints() {
        try {
            return SHOW_HINTS.get();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static float hudDrift() {
        try {
            return (float) Math.max(0.0D, Math.min(3.0D, HUD_DRIFT.get()));
        } catch (Throwable ignored) {
            return 1.0F;
        }
    }

    private static List<EffectEntry> parseEffects(List<? extends String> raw) {
        List<EffectEntry> parsed = new ArrayList<>();
        if (raw == null) {
            return parsed;
        }
        for (String line : raw) {
            EffectEntry entry = parseEffect(line);
            if (entry != null) {
                parsed.add(entry);
            }
        }
        return parsed;
    }

    private static EffectEntry parseEffect(String line) {
        if (line == null) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length == 0) {
            return null;
        }
        String id = parts[0].trim();
        if (id.isEmpty()) {
            return null;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return null;
        }

        int amplifier = 0;
        if (parts.length > 1) {
            String text = parts[1].trim();
            if (!text.isEmpty()) {
                try {
                    amplifier = Integer.parseInt(text);
                } catch (NumberFormatException ignored) {
                    amplifier = 0;
                }
            }
        }
        amplifier = Math.max(0, Math.min(9, amplifier));

        int seconds = DEFAULT_EFFECT_SECONDS;
        double chance = 1.0D;
        if (parts.length > 2) {
            String text = parts[2].trim();
            if (!text.isEmpty()) {
                if (text.endsWith("%")) {
                    // The third field is the chance when it ends in a percent sign.
                    chance = parseChance(text);
                } else {
                    if (text.endsWith("s") || text.endsWith("S")) {
                        text = text.substring(0, text.length() - 1).trim();
                    }
                    try {
                        seconds = Integer.parseInt(text);
                    } catch (NumberFormatException ignored) {
                        seconds = DEFAULT_EFFECT_SECONDS;
                    }
                }
            }
        }
        if (parts.length > 3) {
            String text = parts[3].trim();
            if (!text.isEmpty()) {
                chance = parseChance(text);
            }
        }
        int ticks = Math.max(1, Math.min(3600, seconds)) * 20;

        return new EffectEntry(key, amplifier, ticks, Math.max(0.0D, Math.min(1.0D, chance)));
    }

    private static double parseChance(String text) {
        if (text == null) {
            return 1.0D;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return 1.0D;
        }
        double value;
        if (trimmed.endsWith("%")) {
            String number = trimmed.substring(0, trimmed.length() - 1).trim();
            try {
                value = Double.parseDouble(number) / 100.0D;
            } catch (NumberFormatException ignored) {
                return 1.0D;
            }
        } else {
            try {
                value = Double.parseDouble(trimmed);
            } catch (NumberFormatException ignored) {
                return 1.0D;
            }
        }
        return Math.max(0.0D, Math.min(1.0D, value));
    }
}
