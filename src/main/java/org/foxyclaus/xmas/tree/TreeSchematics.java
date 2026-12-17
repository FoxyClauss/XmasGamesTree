package org.foxyclaus.xmas.tree;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.World;
import org.bukkit.Location;

import java.io.File;
import java.io.FileInputStream;
import java.util.logging.Logger;

public final class TreeSchematics {
    private static File folder;
    private static Logger log;

    public static void init(File dataFolder, Logger logger) {
        folder = new File(dataFolder, "schematics");
        folder.mkdirs();
        log = logger;
    }

    private static Clipboard read(int stage) {
        File file = new File(folder, "tree" + stage + ".schem");
        if (!file.exists()) return null;
        ClipboardFormat format = ClipboardFormats.findByFile(file);
        if (format == null) return null;
        try (ClipboardReader reader = format.getReader(new FileInputStream(file))) {
            return reader.read();
        } catch (Exception ex) {
            log.warning("Не удалось прочитать " + file.getName() + ": " + ex.getMessage());
            return null;
        }
    }

    // Запоминает местность там, куда могут встать схемы всех уровней
    public static Clipboard backup(Location loc) {
        BlockVector3 to = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        BlockVector3 min = null;
        BlockVector3 max = null;
        for (int stage = 0; stage <= TreeManager.THRESHOLDS.length; stage++) {
            Clipboard schem = read(stage);
            if (schem == null) continue;
            BlockVector3 from = to.add(schem.getMinimumPoint().subtract(schem.getOrigin()));
            BlockVector3 till = to.add(schem.getMaximumPoint().subtract(schem.getOrigin()));
            min = min == null ? from : min.getMinimum(from);
            max = max == null ? till : max.getMaximum(till);
        }
        if (min == null) return null;

        World world = BukkitAdapter.adapt(loc.getWorld());
        CuboidRegion region = new CuboidRegion(world, min, max);
        BlockArrayClipboard backup = new BlockArrayClipboard(region);
        try (EditSession session = WorldEdit.getInstance().newEditSession(world)) {
            Operations.complete(new ForwardExtentCopy(session, region, backup, region.getMinimumPoint()));
            return backup;
        } catch (Exception ex) {
            log.warning("Не удалось запомнить местность: " + ex.getMessage());
            return null;
        }
    }

    // Возвращает местность такой, какой она была до установки ёлки
    public static boolean restore(Tree tree) {
        if (tree.backup == null) return false;
        try (EditSession session = WorldEdit.getInstance()
                .newEditSession(BukkitAdapter.adapt(tree.center.getWorld()))) {
            Operations.complete(new ClipboardHolder(tree.backup)
                    .createPaste(session)
                    .to(tree.backup.getOrigin())
                    .ignoreAirBlocks(false)
                    .build());
            return true;
        } catch (Exception ex) {
            log.warning("Не удалось восстановить местность: " + ex.getMessage());
            return false;
        }
    }

    public static boolean paste(Tree tree, int stage) {
        File file = new File(folder, "tree" + stage + ".schem");
        if (!file.exists()) {
            log.warning("Нет файла схемы: " + file.getAbsolutePath());
            return false;
        }
        ClipboardFormat format = ClipboardFormats.findByFile(file);
        if (format == null) {
            log.warning("Неизвестный формат схемы: " + file.getName());
            return false;
        }
        Location loc = tree.center;
        try (ClipboardReader reader = format.getReader(new FileInputStream(file))) {
            Clipboard clipboard = reader.read();
            try (EditSession session = WorldEdit.getInstance()
                    .newEditSession(BukkitAdapter.adapt(loc.getWorld()))) {
                Operation op = new ClipboardHolder(clipboard)
                        .createPaste(session)
                        .to(BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()))
                        .ignoreAirBlocks(false)
                        .build();
                Operations.complete(op);
            }
            return true;
        } catch (Exception ex) {
            log.warning("Не удалось вставить " + file.getName() + ": " + ex.getMessage());
            return false;
        }
    }
}