package org.foxyclaus.xmas.tree;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import org.bukkit.Location;

public class Tree {
    public final String team;
    public final Location center;
    public int level = 0;   // 0 = начальная ёлка
    public int toys = 0;
    public Clipboard backup;   // местность до установки ёлки

    public Tree(String team, Location center) {
        this.team = team;
        this.center = center;
    }
}