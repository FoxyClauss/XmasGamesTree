package org.foxyclaus.xmas.chest;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.foxyclaus.xmas.tree.ToyItem;

import java.util.concurrent.ThreadLocalRandom;

// Игрушки для ёлок: amount штук в случайных слотах.
public class ToyLoot implements ChestLoot {
    @Override
    public void fill(Inventory inv, int amount) {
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

    @Override
    public String describe(Inventory inv) {
        int toys = 0;
        for (ItemStack item : inv.getContents()) {
            if (ToyItem.isToy(item)) toys += item.getAmount();
        }
        return "игрушек " + toys;
    }
}
