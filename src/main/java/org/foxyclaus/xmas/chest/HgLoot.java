package org.foxyclaus.xmas.chest;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

// Лут для Голодных игр: обычные и премиальные сундуки
public class HgLoot implements ChestLoot {
    private static final int COMMON = 10;       // вес обычного предмета
    private static final int NETHERITE = 1;     // вес незеритового меча (очень редкий)

    private record Entry(int weight, Supplier<ItemStack> item) {}

    private final List<Entry> table = new ArrayList<>();

    public HgLoot(boolean premium) {
        if (premium) {
            for (Material m : new Material[]{Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE,
                    Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS, Material.DIAMOND_SWORD}) {
                plain(m);
            }
            table.add(new Entry(NETHERITE, () -> new ItemStack(Material.NETHERITE_SWORD)));
            table.add(new Entry(COMMON, HgLoot::powerBow));
        } else {
            for (Material m : new Material[]{Material.IRON_HELMET, Material.IRON_CHESTPLATE,
                    Material.IRON_LEGGINGS, Material.IRON_BOOTS, Material.IRON_SWORD, Material.BOW}) {
                plain(m);
            }
        }
        // расходники одинаковые для обоих типов сундуков
        table.add(new Entry(COMMON, () -> new ItemStack(Material.ARROW, rnd(6, 16))));
        table.add(new Entry(COMMON, () -> potion(Material.POTION, PotionType.HEALING)));
        table.add(new Entry(COMMON, () -> potion(Material.SPLASH_POTION, PotionType.HARMING)));
        table.add(new Entry(COMMON, () -> new ItemStack(Material.APPLE, rnd(1, 3))));
        table.add(new Entry(COMMON, () -> new ItemStack(Material.COOKED_BEEF, rnd(2, 4))));
        table.add(new Entry(COMMON, () -> new ItemStack(Material.PORKCHOP, rnd(1, 3))));
    }

    private void plain(Material m) {
        table.add(new Entry(COMMON, () -> new ItemStack(m)));
    }

    private static ItemStack powerBow() {
        ItemStack bow = new ItemStack(Material.BOW);
        bow.addEnchantment(Enchantment.POWER, 3);
        return bow;
    }

    private static ItemStack potion(Material type, PotionType effect) {
        ItemStack item = new ItemStack(type);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setBasePotionType(effect);
        item.setItemMeta(meta);
        return item;
    }

    private static int rnd(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    // Кладёт amount разных предметов в случайные слоты
    @Override
    public void fill(Inventory inv, int amount) {
        List<Entry> pool = new ArrayList<>(table);
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < inv.getSize(); i++) slots.add(i);
        Collections.shuffle(slots);

        int count = Math.min(amount, Math.min(pool.size(), slots.size()));
        for (int i = 0; i < count; i++) {
            Entry entry = pick(pool);
            pool.remove(entry);
            inv.setItem(slots.get(i), entry.item().get());
        }
    }

    private static Entry pick(List<Entry> pool) {
        int total = 0;
        for (Entry e : pool) total += e.weight();
        int r = ThreadLocalRandom.current().nextInt(total);
        for (Entry e : pool) {
            r -= e.weight();
            if (r < 0) return e;
        }
        return pool.get(pool.size() - 1);
    }

    @Override
    public String describe(Inventory inv) {
        int slots = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && !item.getType().isAir()) slots++;
        }
        return "предметов " + slots;
    }
}
