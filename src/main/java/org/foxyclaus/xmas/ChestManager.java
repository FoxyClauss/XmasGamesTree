package org.foxyclaus.xmas;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

public class ChestManager {
    private static final String TEMPLATE = """
            {
              "min": 1,
              "max": 3,
              "chests": []
            }
            """;

    private record ChestPoint(String world, int x, int y, int z, Integer min, Integer max) {}
    private record Config(Integer min, Integer max, List<ChestPoint> chests) {}

    private final File file;
    private final Logger log;
    private List<ChestPoint> points = List.of();
    private int defaultMin = 1;
    private int defaultMax = 3;

    public ChestManager(File dataFolder, Logger log) {
        this.file = new File(dataFolder, "chests.json");
        this.log = log;
    }

    // Читает chests.json. Если файла нет, создаёт шаблон
    public boolean load() {
        try {
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                Files.writeString(file.toPath(), TEMPLATE, StandardCharsets.UTF_8);
            }
            String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Config config = new Gson().fromJson(json, Config.class);
            if (config == null || config.chests() == null) {
                return false;
            }
            points = new ArrayList<>(config.chests());
            defaultMin = config.min() != null ? config.min() : 1;
            defaultMax = config.max() != null ? config.max() : 5;
            return true;
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }

    public String add(Block block) {
        if (!load()) return "Ошибка в chests.json, смотри консоль";
        if (points.stream().anyMatch(point -> isAt(point, block))) return "Этот сундук уже в списке";
        points.add(new ChestPoint(block.getWorld().getName(), block.getX(), block.getY(), block.getZ(), null, null));
        return save() ? "Сундук добавлен, всего: " + points.size() : "Не удалось сохранить, смотри консоль";
    }

    public String remove(Block block) {
        if (!load()) return "Ошибка в chests.json, смотри консоль";
        if (!points.removeIf(point -> isAt(point, block))) return "Этого сундука нет в списке";
        return save() ? "Сундук убран, осталось: " + points.size() : "Не удалось сохранить, смотри консоль";
    }

    private boolean isAt(ChestPoint point, Block block) {
        return point != null && block.getWorld().getName().equals(point.world()) && point.x() == block.getX() && point.y() == block.getY() && point.z() == block.getZ();
    }

    private boolean save() {
        try {
            String json = new GsonBuilder().setPrettyPrinting().create().toJson(new Config(defaultMin, defaultMax, points));
            Files.writeString(file.toPath(), json, StandardCharsets.UTF_8);
            return true;
        } catch (IOException ex) {
            log.warning("Не удалось сохранить chests.json: " + ex.getMessage());
            return false;
        }
    }

    // Перегенерирует все сундуки из списка. Возвращает их число
    public int fill() {
        int filled = 0;
        for (ChestPoint point : points) {
            if (point == null || point.world() == null) continue;
            World world = Bukkit.getWorld(point.world());
            if (world == null) {
                log.warning("Нет мира: " + point.world());
                continue;
            }
            Block block = world.getBlockAt(point.x(), point.y(), point.z());
            // сундук ставится вместо воздуха, снега, травы и воды
            if (block.isReplaceable()) block.setType(Material.CHEST);

            if (!(block.getState() instanceof Container container)) {
                log.warning("Блок занят, сундук не поставлен: " + point.x() + " " + point.y() + " " + point.z());
                continue;
            }
            // у двойного сундука берём только половину на этих координатах
            Inventory inv = container instanceof Chest chest ? chest.getBlockInventory() : container.getInventory();
            put(inv, randomAmount(point));
            filled++;
        }
        return filled;
    }

    // Что сейчас стоит в точках из списка. В мире ничего не меняет
    public List<String> report() {
        List<String> lines = new ArrayList<>();
        for (ChestPoint point : points) {
            if (point == null || point.world() == null) continue;
            String where = point.world() + " " + point.x() + " " + point.y() + " " + point.z();
            World world = Bukkit.getWorld(point.world());
            if (world == null) {
                lines.add("- " + where + ": нет такого мира");
                continue;
            }
            Block block = world.getBlockAt(point.x(), point.y(), point.z());
            if (block.getState() instanceof Container container) {
                Inventory inv = container instanceof Chest chest ? chest.getBlockInventory() : container.getInventory();
                int toys = 0;
                for (ItemStack item : inv.getContents()) {
                    if (ToyItem.isToy(item)) toys += item.getAmount();
                }
                lines.add("- " + where + ": " + block.getType().name().toLowerCase() + ", игрушек " + toys);
            } else if (block.isReplaceable()) {
                lines.add("- " + where + ": пусто, сундук появится после regen");
            } else {
                lines.add("- " + where + ": занято блоком " + block.getType().name().toLowerCase());
            }
        }
        return lines;
    }

    private int randomAmount(ChestPoint point) {
        int min = point.min() != null ? point.min() : defaultMin;
        int max = point.max() != null ? point.max() : defaultMax;
        min = Math.max(0, Math.min(min, 1));
        max = Math.max(min, Math.min(max, 3));
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    private void put(Inventory inv, int amount) {
        inv.clear();
        for (int i = 0; i < amount; i++) {
            int slot = ThreadLocalRandom.current().nextInt(inv.getSize());
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType().isAir()) {
                inv.setItem(slot, ToyItem.create(1));
            } else {
                item.setAmount(item.getAmount() + 1);
                inv.setItem(slot, item);
            }
        }
    }
}