package org.foxyclaus.xmas.tree;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

public class TreeManager {
    // пороги игрушек для 1, 2, 3 уровня
    public static final int[] THRESHOLDS = {10, 15, 20};

    private final Map<String, Tree> trees = new TreeMap<>();

    private String winner;   // первая команда, дошедшая до максимума

    public void set(String team, Location center) {
        if (team.equals(winner)) winner = null;
        trees.put(team, new Tree(team, center));
    }

    // true, только если эта ёлка первой дошла до максимального уровня
    public boolean claimWin(Tree tree) {
        if (winner != null || tree.level < THRESHOLDS.length) return false;
        winner = tree.team;
        return true;
    }
    public Tree get(String team) { return trees.get(team); }

    public Collection<Tree> all() { return trees.values(); }

    public void reset(Tree tree) {
        if (tree.team.equals(winner)) winner = null;
        tree.level = 0;
        tree.toys = 0;
    }

    public void remove(Tree tree) {
        if (tree.team.equals(winner)) winner = null;
        trees.remove(tree.team);
    }

    public void addToys(Tree tree, int amount) {
        tree.toys += amount;
        while (tree.level < THRESHOLDS.length && tree.toys >= THRESHOLDS[tree.level]) {
            tree.level++;
            Bukkit.getPluginManager().callEvent(new TreeLevelUpEvent(tree));
        }
    }
}