package com.github.squi2rel.vp.i18n;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;

public final class PaperTexts {
    private PaperTexts() {
    }

    public static void send(CommandSender recipient, Component message) {
        if ((Object) recipient instanceof Audience audience) audience.sendMessage(message);
        else recipient.sendMessage(LegacyComponentSerializer.legacySection().serialize(message));
    }

    public static void actionBar(Player recipient, Component message) {
        if ((Object) recipient instanceof Audience audience) audience.sendActionBar(message);
        else recipient.spigot().sendMessage(net.md_5.bungee.api.ChatMessageType.ACTION_BAR,
                net.md_5.bungee.api.chat.TextComponent.fromLegacyText(LegacyComponentSerializer.legacySection().serialize(message)));
    }

    public static Component text(VpTranslation translation) {
        if (translation == null || translation.isEmpty()) {
            return Component.empty();
        }
        if (translation.isLiteral()) {
            return Component.text(translation.fallback());
        }
        ComponentLike[] args = translation.args().stream()
                .map(Component::text)
                .toArray(ComponentLike[]::new);
        return Component.translatable(translation.key(), translation.fallback(), args);
    }
}
