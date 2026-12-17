package org.foxyclaus.xmas.tree;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;

public final class ToyItem {
    private static final UUID HEAD_ID = new UUID(
            ((long) -477148720 << 32) | (1806572179 & 0xffffffffL),
            ((long) -351902955 << 32) | (1787144623 & 0xffffffffL));

    private static final String TEXTURE = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvMjk5MmZiMDY3MzYzNjIwYTc2YWNkYzFhNjNmNjBiZTgzMDc3YTJhOTlmOTljNWQ0MzYyYWVkN2E3YjIzMiJ9fX0=";

    private static NamespacedKey key;

    public static void init(JavaPlugin plugin) {
        key = new NamespacedKey(plugin, "toy");
    }

    public static ItemStack create(int amount) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD, amount);
        SkullMeta meta = (SkullMeta) item.getItemMeta();

        PlayerProfile profile = Bukkit.createProfile(HEAD_ID);
        profile.setProperty(new ProfileProperty("textures", TEXTURE));
        meta.setPlayerProfile(profile);

        meta.displayName(Component.text("Игрушка для елки", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD, TextDecoration.UNDERLINED)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(
                Component.text("Head ID: 5205", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("mcheads.ru", NamedTextColor.BLUE)
                        .decoration(TextDecoration.ITALIC, false)));

        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isToy(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
