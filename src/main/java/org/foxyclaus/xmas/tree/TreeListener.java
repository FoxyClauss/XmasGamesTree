package org.foxyclaus.xmas.tree;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scoreboard.Team;

public class TreeListener implements Listener {
    static final double RADIUS = 4.5;
    private final TreeManager manager;

    public TreeListener(TreeManager manager) { this.manager = manager; }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (!e.hasChangedBlock()) return;   // реагируем только на смену блока

        Player p = e.getPlayer();
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getEntryTeam(p.getName());
        if (team == null) return;

        Tree tree = manager.get(team.getName());
        if (tree == null) return;

        Location to = e.getTo();
        if (!to.getWorld().equals(tree.center.getWorld())) return;
        if (to.distance(tree.center) > RADIUS) return;

        PlayerInventory inv = p.getInventory();
        int count = 0;
        ItemStack[] contents = inv.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (ToyItem.isToy(contents[i])) {
                count += contents[i].getAmount();
                inv.setItem(i, null);
            }
        }
        if (count == 0) return;

        // сначала пишем, кто сколько принёс: addToys сразу вызывает повышение уровня
        Bukkit.broadcast(Component.textOfChildren(
                prefix(),
                Component.text(p.getName(), NamedTextColor.YELLOW, TextDecoration.BOLD),
                gray(" принёс игрушки на ёлку команды "),
                teamName(tree.team),
                gray(": "),
                Component.text("+" + count, NamedTextColor.GREEN, TextDecoration.BOLD),
                gray(" (всего " + (tree.toys + count) + ")")));

        manager.addToys(tree, count);
    }

    // игрушку-голову нельзя поставить блоком, иначе она потеряет метку
    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        if (ToyItem.isToy(e.getItemInHand())) e.setCancelled(true);
    }

    @EventHandler
    public void onLevelUp(TreeLevelUpEvent e) {
        Tree tree = e.getTree();
        TreeSchematics.paste(tree, tree.level);

        Title title = Title.title(
                Component.textOfChildren(
                        Component.text("Ёлка команды ", NamedTextColor.WHITE),
                        teamName(tree.team)),
                Component.text("Уровень " + tree.level, NamedTextColor.GREEN, TextDecoration.BOLD));
        Bukkit.getOnlinePlayers().forEach(pl -> pl.showTitle(title));

        Bukkit.broadcast(Component.textOfChildren(
                prefix(),
                gray("Ёлка команды "),
                teamName(tree.team),
                gray(" повысилась до "),
                Component.text("уровня " + tree.level, NamedTextColor.GREEN, TextDecoration.BOLD)));

        if (manager.claimWin(tree)) {
            Component line = Component.text("★━━━━━━━━━━━━━━━━━━━━★", NamedTextColor.GOLD);
            Bukkit.broadcast(line);
            Bukkit.broadcast(Component.textOfChildren(
                    Component.text("  ПОБЕДИЛА КОМАНДА ", NamedTextColor.GOLD, TextDecoration.BOLD),
                    teamName(tree.team),
                    Component.text("!", NamedTextColor.GOLD, TextDecoration.BOLD)));
            Bukkit.broadcast(line);
        }
    }

    private static Component prefix() {
        return Component.text("[XMAS] ", NamedTextColor.RED, TextDecoration.BOLD);
    }

    private static Component gray(String text) {
        return Component.text(text, NamedTextColor.GRAY);
    }

    // название в цвете команды из /team, если он не задан, то голубое
    private static Component teamName(String name) {
        Team team = Bukkit.getScoreboardManager().getMainScoreboard().getTeam(name);
        TextColor color = team != null && team.hasColor() ? team.color() : NamedTextColor.AQUA;
        return Component.text(name, color, TextDecoration.BOLD);
    }
}
