package org.foxyclaus.xmas;

import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Set;

public class XmasCommand implements CommandExecutor {
    private static final Set<String> ADMIN = Set.of("set", "reset", "givetoy", "delete", "fill", "reload", "regen", "chests", "addchest", "delchest");

    private final TreeManager manager;
    private final ChestManager chests;

    public XmasCommand(TreeManager manager, ChestManager chests) {
        this.manager = manager;
        this.chests = chests;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("/xmas <list|info|set|reset|givetoy|delete|fill|reload|regen|chests|addchest|delchest>");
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
            case "fill" -> sender.sendMessage("Заполнено сундуков: " + chests.fill());
            case "reload" -> sender.sendMessage(chests.load()
                    ? "chests.json перечитан" : "Ошибка в chests.json, смотри консоль");
            case "regen" -> {
                if (!chests.load()) { sender.sendMessage("Ошибка в chests.json, смотри консоль"); return true; }
                sender.sendMessage("Ресурсы обновлены, сундуков: " + chests.fill());
            }
            case "chests" -> {
                var lines = chests.report();
                if (lines.isEmpty()) { sender.sendMessage("В chests.json нет сундуков"); return true; }
                sender.sendMessage("Точки сундуков: " + lines.size());
                lines.forEach(sender::sendMessage);
            }
            case "addchest", "delchest" -> {
                if (!(sender instanceof Player p)) { sender.sendMessage("Только для игроков"); return true; }
                var block = p.getTargetBlockExact(5);
                if (block == null || !(block.getState() instanceof Container)) {
                    p.sendMessage("Наведи прицел на сундук (не дальше 5 блоков)");
                    return true;
                }
                p.sendMessage(sub.equals("addchest") ? chests.add(block) : chests.remove(block));
            }
            default -> sender.sendMessage("Неизвестная подкоманда");
        }
        return true;
    }

    private void reset(Tree tree) {
        manager.reset(tree);
        TreeSchematics.restore(tree);
        TreeSchematics.paste(tree, 0);
    }
}