package org.foxyclaus.xmas.chest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Container;
import org.bukkit.inventory.Inventory;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

// Одна группа сундуков: свой json-файл и свой лут.
public class ChestManager {
    // min/max у сундука необязательны: без них берутся общие
    private record ChestPoint(String world, int x, int y, int z, Integer min, Integer max) {}
    private record Config(Integer min, Integer max, List<ChestPoint> chests) {}

    private final File file;
    private final Logger log;
    private final ChestLoot loot;
    private final int fallbackMin;
    private final int fallbackMax;

    private List<ChestPoint> points = new ArrayList<>();
    private int defaultMin;
    private int defaultMax;

    public ChestManager(File dataFolder, String fileName, int min, int max, ChestLoot loot, Logger log) {
        this.file = new File(dataFolder, fileName);
        this.log = log;
        this.loot = loot;
        this.fallbackMin = min;
        this.fallbackMax = max;
        this.defaultMin = min;
        this.defaultMax = max;
    }

    private String template() {
        return "{\n  \"min\": " + fallbackMin + ",\n  \"max\": " + fallbackMax + ",\n  \"chests\": []\n}\n";
    }

    // Читает json. Если файла нет, создаёт пустой шаблон
    public boolean load() {
        try {
            if (!file.exists()) {
                file.getParentFile().mkdirs();
                Files.writeString(file.toPath(), template(), StandardCharsets.UTF_8);
            }
            String json = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            Config config = new Gson().fromJson(json, Config.class);
            if (config == null || config.chests() == null) {
                log.warning("В " + file.getName() + " нет списка \"chests\"");
                return false;
            }
            points = new ArrayList<>(config.chests());
            defaultMin = config.min() != null ? config.min() : fallbackMin;
            defaultMax = config.max() != null ? config.max() : fallbackMax;
            return true;
        } catch (IOException | RuntimeException ex) {
            log.warning("Не удалось прочитать " + file.getName() + ": " + ex.getMessage());
            return false;
        }
    }

    // Есть ли этот блок в списке (файл перечитывается)
    public boolean has(Block block) {
        load();
        return points.stream().anyMatch(point -> isAt(point, block));
    }

    // Добавляет точку в json
    public String add(Block block) {
        if (!load()) return "Ошибка в " + file.getName() + ", смотри консоль";
        if (points.stream().anyMatch(point -> isAt(point, block))) return "Этот сундук уже в списке";
        points.add(new ChestPoint(block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ(), null, null));
        return save() ? "Сундук добавлен, всего: " + points.size() : "Не удалось сохранить, смотри консоль";
    }

    // Убирает точку из json. Сам сундук остаётся
    public String remove(Block block) {
        if (!load()) return "Ошибка в " + file.getName() + ", смотри консоль";
        if (!points.removeIf(point -> isAt(point, block))) return "Этого сундука нет в списке";
        return save() ? "Сундук убран, осталось: " + points.size() : "Не удалось сохранить, смотри консоль";
    }

    private boolean isAt(ChestPoint point, Block block) {
        return point != null && block.getWorld().getName().equals(point.world())
                && point.x() == block.getX() && point.y() == block.getY() && point.z() == block.getZ();
    }

    private boolean save() {
        try {
            String json = new GsonBuilder().setPrettyPrinting().create().toJson(new Config(defaultMin, defaultMax, points));
            Files.writeString(file.toPath(), json, StandardCharsets.UTF_8);
            return true;
        } catch (IOException ex) {
            log.warning("Не удалось сохранить " + file.getName() + ": " + ex.getMessage());
            return false;
        }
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
                lines.add("- " + where + ": " + block.getType().name().toLowerCase()
                        + ", " + loot.describe(inventoryOf(container)));
            } else if (block.isReplaceable()) {
                lines.add("- " + where + ": пусто, сундук появится после regen");
            } else {
                lines.add("- " + where + ": занято блоком " + block.getType().name().toLowerCase());
            }
        }
        return lines;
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
                log.warning("Блок занят, сундук не поставлен: "
                        + point.x() + " " + point.y() + " " + point.z());
                continue;
            }
            Inventory inv = inventoryOf(container);
            inv.clear();
            loot.fill(inv, randomAmount(point));
            filled++;
        }
        return filled;
    }

    // у двойного сундука берём только половину на этих координатах
    private static Inventory inventoryOf(Container container) {
        return container instanceof Chest chest ? chest.getBlockInventory() : container.getInventory();
    }

    private int randomAmount(ChestPoint point) {
        int min = point.min() != null ? point.min() : defaultMin;
        int max = point.max() != null ? point.max() : defaultMax;
        min = Math.max(0, Math.min(min, 64));
        max = Math.max(min, Math.min(max, 64));
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}
