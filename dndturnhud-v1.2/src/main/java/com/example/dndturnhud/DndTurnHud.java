package com.example.dndturnhud;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DnD Turn Banner v1.2
 *
 * 1) 屏幕正中：第 N 轮 / 某某的回合 / 轮到你了（大字）
 * 2) 屏幕顶部：命中与伤害的浮动提示（小字，自动淡出）
 */
@Mod(DndTurnHud.MODID)
public class DndTurnHud {

    public static final String MODID = "dndturnhud";

    private static final Pattern ROUND_ZH = Pattern.compile("第\\s*(\\d+)\\s*轮");
    private static final Pattern ROUND_EN = Pattern.compile("Round\\s*(\\d+)");
    private static final Pattern ACTOR = Pattern.compile("(?:正在行动|行动)[：:]\\s*(\\S.*)$");
    private static final Pattern TURN_ARROW = Pattern.compile("轮到\\s*(\\S{1,20}?)\\s*了");
    private static final Pattern COMBAT_START = Pattern.compile("回合模式");
    private static final Pattern YOUR_TURN_ZH = Pattern.compile("轮到你了|你的回合");
    private static final Pattern YOUR_TURN_EN = Pattern.compile("It'?s your turn", Pattern.CASE_INSENSITIVE);

    /** 末尾的「（4）」是剩余移动力，显示标题时剥掉 */
    private static final Pattern TRAILING_POINTS = Pattern.compile("[（(]\\s*\\d+\\s*[）)]\\s*$");

    /** [战斗] 262 ▶ 食人魔 : 13 ✓ 9 */
    private static final Pattern COMBAT_LINE = Pattern.compile("^(.*?)▶\\s*(.+?)\\s*[：:]\\s*(.+)$");
    private static final Pattern HIT_NUMS = Pattern.compile("(\\d+)\\s*✓\\s*(\\d+)");
    private static final Pattern FIRST_NUM = Pattern.compile("(\\d+)");

    private static final List<Floater> FLOATERS = new ArrayList<>();
    private static final long FLOAT_LIFE_MS = 2600L;

    public DndTurnHud() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, Config.SPEC, "dndturnhud-client.toml");
        MinecraftForge.EVENT_BUS.register(this);
    }

    // ---------------------------------------------------------------- 聊天

    @SubscribeEvent
    public void onChatReceived(ClientChatReceivedEvent event) {
        if (!safeGet(Config.ENABLED) || event.getMessage() == null) {
            return;
        }
        String text = event.getMessage().getString();
        if (text == null || text.isEmpty()) {
            return;
        }
        text = text.trim();

        // 战斗行优先（它带 ▶，不会和轮次行冲突）
        if (safeGet(Config.SHOW_DAMAGE) && text.indexOf('▶') > 0) {
            handleCombatLine(text);
            return;
        }

        if (safeGet(Config.ANNOUNCE_YOUR_TURN)
                && (YOUR_TURN_ZH.matcher(text).find() || YOUR_TURN_EN.matcher(text).find())) {
            showTurn(Component.literal("轮到你了！").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
                    Component.empty());
            return;
        }

        if (COMBAT_START.matcher(text).find()) {
            String order = tail(text, "顺序[：:]\\s*(.+)$");
            Component sub = order.isEmpty() ? Component.empty()
                    : Component.literal("顺序：" + order).withStyle(ChatFormatting.WHITE);
            showRound(Component.literal("战斗开始！").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), sub);
            return;
        }

        Matcher m = ROUND_ZH.matcher(text);
        boolean found = m.find();
        if (!found) {
            m = ROUND_EN.matcher(text);
            found = m.find();
        }
        if (found) {
            String round = m.group(1);
            String who = cleanActor(tail(text, "(?:正在行动|行动)[：:]\\s*(\\S.*)$"));
            Component sub = (safeGet(Config.SHOW_TURN_SUBTITLE) && !who.isEmpty())
                    ? Component.literal(who + " 的回合").withStyle(ChatFormatting.WHITE)
                    : Component.empty();
            showRound(Component.literal("第 " + round + " 轮").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), sub);
            return;
        }

        String actor = cleanActor(tail(text, "(?:正在行动|行动)[：:]\\s*(\\S.*)$"));
        if (!actor.isEmpty() && safeGet(Config.SHOW_TURN_SUBTITLE)) {
            showTurn(Component.literal(actor + " 的回合").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                    Component.empty());
            return;
        }

        Matcher arrow = TURN_ARROW.matcher(text);
        if (arrow.find() && safeGet(Config.SHOW_TURN_SUBTITLE)) {
            String who = arrow.group(1);
            if (!who.equals("你")) {
                showTurn(Component.literal(who + " 的回合").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD),
                        Component.empty());
            }
        }
    }

    private void handleCombatLine(String text) {
        Matcher m = COMBAT_LINE.matcher(text);
        if (!m.find()) {
            return;
        }
        String attacker = stripTags(m.group(1)).trim();
        String target = stripTags(m.group(2)).trim();
        String rest = m.group(3).trim();

        String me = myName();
        boolean iAmTarget = !me.isEmpty() && target.equals(me);
        boolean iAmAttacker = !me.isEmpty() && attacker.equals(me);
        if (!iAmAttacker && !iAmTarget) {
            return; // 只显示和自己有关的
        }

        Matcher hit = HIT_NUMS.matcher(rest);
        if (hit.find()) {
            String roll = hit.group(1);
            String dmg = hit.group(2);
            boolean crit = rest.contains("暴击") || rest.toLowerCase().contains("crit");
            int color = iAmTarget ? 0xFF5555 : (crit ? 0xFFD700 : 0xFFFF55);
            String label = iAmAttacker
                    ? ("对 " + target + " " + dmg + " 点伤害  (掷 " + roll + (crit ? " 暴击)" : " 命中)"))
                    : (attacker + " 打你 " + dmg + " 点  (掷 " + roll + (crit ? " 暴击)" : " 命中)"));
            addFloater(label, color);
            return;
        }

        // 未命中
        Matcher n = FIRST_NUM.matcher(rest);
        String roll = n.find() ? n.group(1) : "?";
        int color = iAmTarget ? 0xFF8888 : 0xAAAAAA;
        addFloater(iAmAttacker ? ("未命中 " + target + "  (掷 " + roll + ")") : (attacker + " 未命中  (掷 " + roll + ")"), color);
    }

    // ---------------------------------------------------------------- 渲染

    @SubscribeEvent
    public void onRender(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || FLOATERS.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        GuiGraphics g = event.getGuiGraphics();
        int centerX = mc.getWindow().getGuiScaledWidth() / 2;
        int y = 8;

        Iterator<Floater> it = FLOATERS.iterator();
        while (it.hasNext()) {
            Floater f = it.next();
            long age = now - f.born;
            if (age > FLOAT_LIFE_MS) {
                it.remove();
                continue;
            }
            int alpha = 255;
            long fade = FLOAT_LIFE_MS - 700;
            if (age > fade) {
                alpha = (int) (255.0 * (FLOAT_LIFE_MS - age) / 700.0);
            }
            alpha = Math.max(0, Math.min(255, alpha));
            int color = (alpha << 24) | (f.rgb & 0xFFFFFF);
            int w = mc.font.width(f.text);
            g.drawString(mc.font, f.text, centerX - w / 2, y, color, true);
            y += 11;
        }
    }

    private static final class Floater {
        final String text;
        final int rgb;
        final long born;

        Floater(String text, int rgb) {
            this.text = text;
            this.rgb = rgb;
            this.born = System.currentTimeMillis();
        }
    }

    private static void addFloater(String text, int rgb) {
        FLOATERS.add(0, new Floater(text, rgb));
        while (FLOATERS.size() > 6) {
            FLOATERS.remove(FLOATERS.size() - 1);
        }
    }

    // ---------------------------------------------------------------- 工具

    private static String myName() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? "" : mc.player.getGameProfile().getName();
    }

    private static String stripTags(String s) {
        return s.replaceAll("^\\[[^\\]]*\\]\\s*", "").replaceAll("\\s+$", "");
    }

    private static String cleanActor(String s) {
        return TRAILING_POINTS.matcher(s).replaceAll("").trim();
    }

    private static String tail(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        return m.find() ? m.group(1).trim() : "";
    }

    private void showRound(Component title, Component subtitle) {
        show(fade(Config.ROUND_FADE_IN, 4), stay(Config.ROUND_STAY, 30), fade(Config.ROUND_FADE_OUT, 12), title, subtitle);
    }

    private void showTurn(Component title, Component subtitle) {
        show(fade(Config.TURN_FADE_IN, 2), stay(Config.TURN_STAY, 20), fade(Config.TURN_FADE_OUT, 10), title, subtitle);
    }

    private void show(int fadeIn, int stayTime, int fadeOut, Component title, Component subtitle) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) {
            return;
        }
        mc.gui.setTimes(fadeIn, stayTime, fadeOut);
        mc.gui.setSubtitle(subtitle);
        mc.gui.setTitle(title);
    }

    private static boolean safeGet(net.minecraftforge.common.ForgeConfigSpec.BooleanValue value) {
        try {
            return value.get();
        } catch (Exception e) {
            return true;
        }
    }

    private static int fade(net.minecraftforge.common.ForgeConfigSpec.IntValue value, int def) {
        try {
            return value.get();
        } catch (Exception e) {
            return def;
        }
    }

    private static int stay(net.minecraftforge.common.ForgeConfigSpec.IntValue value, int def) {
        return fade(value, def);
    }
}
