package org.foxyclaus.xmas;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TreeCommand implements CommandExecutor {
    private final TreeManager manager;

    public TreeCommand(TreeManager manager) { this.manager = manager; }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage("Только для игроков");
            return true;
        }
        if (args.length == 0) {
            p.sendMessage("/tree set <команда> | /tree givetoy [кол-во] | /tree info <команда>");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "set" -> {
                if (args.length < 2) { p.sendMessage("Укажи команду: /tree set red"); return true; }
                manager.set(args[1], p.getLocation());
                TreeSchematics.paste(manager.get(args[1]), 0);
                p.sendMessage("Ёлка команды " + args[1] + " поставлена в твоей позиции");
            }
            case "givetoy" -> {
                int n = 1;
                if (args.length > 1) {
                    try { n = Integer.parseInt(args[1]); }
                    catch (NumberFormatException ex) { p.sendMessage("Число, пожалуйста"); return true; }
                }
                p.getInventory().addItem(ToyItem.create(n));
            }
            case "info" -> {
                if (args.length < 2) { p.sendMessage("Укажи команду"); return true; }
                Tree t = manager.get(args[1]);
                if (t == null) p.sendMessage("Такой ёлки нет");
                else p.sendMessage("Уровень " + t.level + ", игрушек " + t.toys);
            }
            case "stage" -> {
                if (args.length < 3) { p.sendMessage("/tree stage red 2"); return true; }
                Tree t = manager.get(args[1]);
                if (t == null) { p.sendMessage("Такой ёлки нет"); return true; }
                try {
                    boolean ok = TreeSchematics.paste(t, Integer.parseInt(args[2]));
                    p.sendMessage(ok ? "Вставлено" : "Файл схемы не найден, смотри консоль");
                } catch (NumberFormatException ex) {
                    p.sendMessage("Номер должен быть числом");
                }
            }
            default -> p.sendMessage("Неизвестная подкоманда");
        }
        return true;
    }
}