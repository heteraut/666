package com.example.dndturnhud;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 客户端配置。生成位置：
 *   .minecraft/config/dndturnhud-client.toml
 * 改完存盘后重启游戏生效。
 */
public final class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("总开关。false = 完全不弹字。")
            .define("enabled", true);

    public static final ForgeConfigSpec.BooleanValue SHOW_TURN_SUBTITLE = BUILDER
            .comment("换轮时，在大字下面用小字显示「某某 的回合」。")
            .define("showTurnSubtitle", true);

    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_YOUR_TURN = BUILDER
            .comment("轮到自己时弹「轮到你了！」。")
            .define("announceYourTurn", true);

    public static final ForgeConfigSpec.BooleanValue SHOW_DAMAGE = BUILDER
            .comment("屏幕顶部显示命中和伤害的浮动提示（只看和自己有关的战斗行）。")
            .define("showDamage", true);

    public static final ForgeConfigSpec.IntValue ROUND_FADE_IN = BUILDER
            .comment("新的一轮：淡入时长（tick，20 = 1 秒）")
            .defineInRange("roundFadeIn", 4, 0, 200);

    public static final ForgeConfigSpec.IntValue ROUND_STAY = BUILDER
            .comment("新的一轮：停留时长（tick）")
            .defineInRange("roundStay", 30, 1, 400);

    public static final ForgeConfigSpec.IntValue ROUND_FADE_OUT = BUILDER
            .comment("新的一轮：淡出时长（tick）")
            .defineInRange("roundFadeOut", 12, 0, 200);

    public static final ForgeConfigSpec.IntValue TURN_FADE_IN = BUILDER
            .comment("轮到自己：淡入时长（tick）")
            .defineInRange("turnFadeIn", 2, 0, 200);

    public static final ForgeConfigSpec.IntValue TURN_STAY = BUILDER
            .comment("轮到自己：停留时长（tick）")
            .defineInRange("turnStay", 20, 1, 400);

    public static final ForgeConfigSpec.IntValue TURN_FADE_OUT = BUILDER
            .comment("轮到自己：淡出时长（tick）")
            .defineInRange("turnFadeOut", 10, 0, 200);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
