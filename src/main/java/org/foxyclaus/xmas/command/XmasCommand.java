package org.foxyclaus.xmas.command;

import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.foxyclaus.xmas.chest.ChestManager;
import org.foxyclaus.xmas.tree.ToyItem;
import org.foxyclaus.xmas.tree.Tree;
import org.foxyclaus.xmas.tree.TreeManager;
import org.foxyclaus.xmas.tree.TreeSchematics;

import java.util.List;
import java.util.Set;

public class XmasCommand implements CommandExecutor {
    private static final Set<String> ADMIN = Set.of("set", "reset", "givetoy", "delete", "fill", "reload", "regen", "chests", "addchest", "addpremiumchest", "delchest");
    private static final String GROUPS = "<treeevent|hgevent|all>";

    private final TreeManager manager;
    private final ChestManager treeChests;
    private final ChestManager hgChests;
    private final ChestManager hgPremiumChests;

    public XmasCommand(TreeManager manager, ChestManager treeChests,
                       ChestManager hgChests, ChestManager hgPremiumChests) {
        this.manager = manager;
        this.treeChests = treeChests;
        this.hgChests = hgChests;
        this.hgPremiumChests = hgPremiumChests;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("/xmas <list | info | set | reset | givetoy | delete | chests | regen | fill | reload" + "|addchest | addpremiumchest | delchest>");
            return true;
        }
        String sub = args[0].toLowerCase();
        if (ADMIN.contains(sub) && !sender.hasPermission("xmas.admin")) {
            sender.sendMessage("Нет прав");
            return true;
        }

        switch (sub) {
            case "set" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                if (args.length < 2) { p.sendMessage("/xmas set <команда>"); return true; }
                Tree old = manager.get(args[1]);
                if (old != null) TreeSchematics.restore(old);   // переносим ёлку
                manager.set(args[1], p.getLocation());
                Tree tree = manager.get(args[1]);
                tree.backup = TreeSchematics.backup(tree.center);
                TreeSchematics.paste(tree, 0);
                p.sendMessage("Ёлка команды " + args[1] + " поставлена в твоей позиции");
            }
            case "reset" -> {
                if (args.length < 2) { sender.sendMessage("/xmas reset <команда|all>"); return true; }
                if (args[1].equalsIgnoreCase("all")) {
                    manager.all().forEach(this::reset);
                    sender.sendMessage("Все ёлки сброшены: " + manager.all().size());
                } else {
                    Tree t = manager.get(args[1]);
                    if (t == null) { sender.sendMessage("Такой ёлки нет"); return true; }
                    reset(t);
                    sender.sendMessage("Ёлка команды " + t.team + " сброшена");
                }
            }
            case "list" -> {
                if (manager.all().isEmpty()) { sender.sendMessage("Ёлок пока нет"); return true; }
                sender.sendMessage("Ёлки команд:");
                for (Tree t : manager.all()) {
                    String toys = t.level < TreeManager.THRESHOLDS.length
                            ? t.toys + "/" + TreeManager.THRESHOLDS[t.level]
                            : t.toys + " (максимум)";
                    sender.sendMessage("- " + t.team + ": уровень " + t.level + ", игрушек " + toys
                            + ", " + t.center.getWorld().getName() + " " + t.center.getBlockX()
                            + " " + t.center.getBlockY() + " " + t.center.getBlockZ());
                }
            }
            case "info" -> {
                if (args.length < 2) { sender.sendMessage("/xmas info <команда>"); return true; }
                Tree t = manager.get(args[1]);
                if (t == null) sender.sendMessage("Такой ёлки нет");
                else sender.sendMessage("Уровень " + t.level + ", игрушек " + t.toys);
            }
            case "givetoy" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                int n = 1;
                if (args.length > 1) {
                    try { n = Integer.parseInt(args[1]); }
                    catch (NumberFormatException ex) { p.sendMessage("Число, пожалуйста"); return true; }
                }
                if (n < 1 || n > 2304) { p.sendMessage("Количество от 1 до 2304"); return true; }
                p.getInventory().addItem(ToyItem.create(n));
            }
            case "delete" -> {
                if (args.length < 2) { sender.sendMessage("/xmas delete <команда>"); return true; }
                Tree t = manager.get(args[1]);
                if (t == null) { sender.sendMessage("Такой ёлки нет"); return true; }
                boolean restored = TreeSchematics.restore(t);
                manager.remove(t);
                sender.sendMessage("Ёлка команды " + t.team + " удалена"
                        + (restored ? "" : ", но блоки убрать не удалось"));
            }
            case "chests" -> {
                String group = args.length > 1 ? args[1].toLowerCase() : "all";
                switch (group) {
                    case "treeevent" -> report(sender, "Сундуки ёлок (treeevent)", treeChests);
                    case "hgevent" -> {
                        report(sender, "Голодные игры, обычные (hgevent)", hgChests);
                        report(sender, "Голодные игры, премиум (hgevent)", hgPremiumChests);
                    }
                    case "all" -> {
                        report(sender, "Сундуки ёлок (treeevent)", treeChests);
                        report(sender, "Голодные игры, обычные (hgevent)", hgChests);
                        report(sender, "Голодные игры, премиум (hgevent)", hgPremiumChests);
                    }
                    default -> sender.sendMessage("/xmas chests " + GROUPS);
                }
            }
            case "regen", "fill" -> {
                List<ChestManager> groups = args.length > 1 ? groups(args[1]) : null;
                if (groups == null) { sender.sendMessage("/xmas " + sub + " " + GROUPS); return true; }
                int filled = 0;
                for (ChestManager group : groups) {
                    // regen перечитывает файл, fill берёт то, что уже загружено
                    if (sub.equals("regen") && !group.load()) {
                        sender.sendMessage("Ошибка в json-файле, смотри консоль");
                        continue;
                    }
                    filled += group.fill();
                }
                sender.sendMessage("Сундуков обновлено: " + filled);
            }
            case "reload" -> {
                boolean ok = treeChests.load() & hgChests.load() & hgPremiumChests.load();
                sender.sendMessage(ok ? "Файлы сундуков перечитаны" : "Ошибка в json-файле, смотри консоль");
            }
            case "addchest" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                String event = args.length > 1 ? args[1].toLowerCase() : "";
                switch (event) {
                    case "treeevent" -> addChest(p, treeChests, "treeevent");
                    case "hgevent" -> addChest(p, hgChests, "hgevent");
                    default -> p.sendMessage("/xmas addchest <treeevent | hgevent>");
                }
            }
            case "addpremiumchest" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                if (args.length < 2 || !args[1].equalsIgnoreCase("hgevent")) {
                    p.sendMessage("/xmas addpremiumchest hgevent");
                    return true;
                }
                addChest(p, hgPremiumChests, "hgevent, премиум");
            }
            case "delchest" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                Block block = target(p);
                if (block == null) return true;
                boolean found = false;
                for (ChestManager group : groups("all")) {
                    if (group.has(block)) {
                        found = true;
                        p.sendMessage(group.remove(block));
                    }
                }
                if (!found) p.sendMessage("Этого сундука нет ни в одном списке");
            }
            default -> sender.sendMessage("Неизвестная подкоманда");
        }
        return true;
    }

    private List<ChestManager> groups(String name) {
        return switch (name.toLowerCase()) {
            case "treeevent" -> List.of(treeChests);
            case "hgevent" -> List.of(hgChests, hgPremiumChests);
            case "all" -> List.of(treeChests, hgChests, hgPremiumChests);
            default -> null;
        };
    }

    // сундук, на который смотрит игрок (до 5 блоков)
    private Block target(Player p) {
        Block block = p.getTargetBlockExact(5);
        if (block == null || !(block.getState() instanceof Container)) {
            p.sendMessage("Наведи прицел на сундук (не дальше 5 блоков)");
            return null;
        }
        return block;
    }

    private void addChest(Player p, ChestManager group, String label) {
        Block block = target(p);
        if (block == null) return;
        for (ChestManager other : groups("all")) {
            if (other.has(block)) {
                p.sendMessage("Этот сундук уже в одном из списков (/xmas chests)");
                return;
            }
        }
        p.sendMessage(group.add(block) + " (" + label + ")");
    }

    private void report(CommandSender sender, String title, ChestManager group) {
        List<String> lines = group.report();
        sender.sendMessage(title + ": " + lines.size());
        lines.forEach(sender::sendMessage);
    }

    private void reset(Tree tree) {
        manager.reset(tree);
        TreeSchematics.restore(tree);   // убираем остатки большой ёлки
        TreeSchematics.paste(tree, 0);
    }
}
