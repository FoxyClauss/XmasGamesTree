package org.foxyclaus.xmas;
import org.bukkit.plugin.java.JavaPlugin;
import org.foxyclaus.xmas.chest.ChestManager;
import org.foxyclaus.xmas.chest.HgLoot;
import org.foxyclaus.xmas.chest.ToyLoot;
import org.foxyclaus.xmas.command.XmasCommand;
import org.foxyclaus.xmas.tree.ToyItem;
import org.foxyclaus.xmas.tree.TreeListener;
import org.foxyclaus.xmas.tree.TreeManager;
import org.foxyclaus.xmas.tree.TreeSchematics;

public final class XmasGames extends JavaPlugin {
    @Override
    public void onEnable() {
        TreeSchematics.init(getDataFolder(), getLogger());
        ToyItem.init(this);
        TreeManager manager = new TreeManager();
        getServer().getPluginManager().registerEvents(new TreeListener(manager), this);

        // у каждой группы сундуков свой файл: имя, мин./макс. по умолчанию, лут
        ChestManager treeChests = new ChestManager(getDataFolder(), "chests.json", 1, 3,
                new ToyLoot(), getLogger());
        ChestManager hgChests = new ChestManager(getDataFolder(), "hg_chests.json", 2, 4,
                new HgLoot(false), getLogger());
        ChestManager hgPremiumChests = new ChestManager(getDataFolder(), "hg_premium_chests.json", 3, 3,
                new HgLoot(true), getLogger());
        treeChests.load();
        hgChests.load();
        hgPremiumChests.load();

        getCommand("xmas").setExecutor(new XmasCommand(manager, treeChests, hgChests, hgPremiumChests));
        getLogger().info("XmasGames запущен");
    }
}
