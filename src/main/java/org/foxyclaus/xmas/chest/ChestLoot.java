package org.foxyclaus.xmas.chest;

import org.bukkit.inventory.Inventory;

public interface ChestLoot {
    void fill(Inventory inv, int amount);
    String describe(Inventory inv);
}
