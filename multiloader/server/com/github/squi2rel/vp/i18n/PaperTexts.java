package com.github.squi2rel.vp.i18n;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class PaperTexts {
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static volatile Messages messages = new Messages(Map.of(), Map.of(), Component.empty());

    private PaperTexts() {}

    public static void send(CommandSender recipient, Component message) {
        if ((Object) recipient instanceof Audience audience) audience.sendMessage(message);
        else recipient.sendMessage(LegacyComponentSerializer.legacySection().serialize(message));
    }

    public static void actionBar(Player recipient, Component message) {
        if ((Object) recipient instanceof Audience audience) audience.sendActionBar(message);
        else recipient.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                net.md_5.bungee.api.chat.TextComponent.fromLegacyText(LegacyComponentSerializer.legacySection().serialize(message)));
    }

    static void install(Map<String, String> defaults, Map<String, String> overrides) {
        Component prefix = MINI_MESSAGE.deserialize(overrides.getOrDefault("prefix", defaults.getOrDefault("prefix", "")));
        messages = new Messages(Map.copyOf(defaults), Map.copyOf(overrides), prefix);
    }

    public static Component text(String key, Object... args) {
        return text(VpTranslation.of(key, key, args));
    }

    public static Component text(VpTranslation translation) {
        return text(messages, translation);
    }

    private static Component text(Messages snapshot, VpTranslation translation) {
        if (translation == null || translation.isEmpty()) return Component.empty();
        if (translation.isLiteral()) return Component.text(translation.fallback());
        String template = snapshot.overrides().getOrDefault(translation.key(), snapshot.defaults().get(translation.key()));
        if (template != null) return render(template, translation.args());
        ComponentLike[] args = translation.args().stream().map(Component::text).toArray(ComponentLike[]::new);
        return Component.translatable(translation.key(), translation.fallback(), args);
    }

    public static Component prefixed(VpTranslation translation) {
        Messages snapshot = messages;
        return snapshot.prefix().append(text(snapshot, translation));
    }

    public static void send(CommandSender sender, String key, Object... args) {
        send(sender, prefixed(VpTranslation.of(key, key, args)));
    }

    public static VpTranslation forClient(VpTranslation translation) {
        String template = messages.overrides().get(translation.key());
        if (template == null) return translation;
        String plain = PlainTextComponentSerializer.plainText().serialize(render(template, translation.args()));
        return plain.length() <= 1024 && plain.getBytes(StandardCharsets.UTF_8).length <= 3072
                ? VpTranslation.literal(plain) : translation;
    }

    static Component render(String template, List<String> args) {
        // 参数作为纯文本组件插入，避免玩家名、链接或区域名被解释成格式标签。
        return MINI_MESSAGE.deserialize(template, TagResolver.resolver("arg", (queue, context) -> {
            int index = queue.popOr("Missing argument index").asInt().orElse(-1);
            return Tag.inserting(index >= 0 && index < args.size() ? Component.text(args.get(index)) : Component.empty());
        }));
    }

    public static String plain(String key) {
        return PlainTextComponentSerializer.plainText().serialize(text(key));
    }

    public static Component helpLink(Component text, String topic) {
        return text.clickEvent(ClickEvent.suggestCommand("/cloudvideo:cloudvideo help " + topic));
    }

    private record Messages(Map<String, String> defaults, Map<String, String> overrides, Component prefix) {}
}
