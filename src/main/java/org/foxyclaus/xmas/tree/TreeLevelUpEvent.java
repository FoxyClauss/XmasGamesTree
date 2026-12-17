package org.foxyclaus.xmas.tree;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

public class TreeLevelUpEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Tree tree;

    public TreeLevelUpEvent(Tree tree) { this.tree = tree; }
    public Tree getTree() { return tree; }

    @Override public HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
