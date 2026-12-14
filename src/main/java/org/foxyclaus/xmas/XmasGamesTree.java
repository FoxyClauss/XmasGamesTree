package org.foxyclaus.xmas;
import org.bukkit.plugin.java.JavaPlugin;

public final class XmasGamesTree extends JavaPlugin {
    @Override
    public void onEnable() {
        TreeSchematics.init(getDataFolder(), getLogger());
        ToyItem.init(this);
        TreeManager manager = new TreeManager();
        getServer().getPluginManager().registerEvents(new TreeListener(manager), this);
        ChestManager chests = new ChestManager(getDataFolder(), getLogger());
        chests.load();
        getCommand("xmas").setExecutor(new XmasCommand(manager, chests));

        getCommand("ping").setExecutor((sender, command, label, args) -> {
            sender.sendMessage("pong");
            return true;
        });
        getLogger().info("XmasGames запущен");
    }
}
