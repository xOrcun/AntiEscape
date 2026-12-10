package org.xorcun.antiescape;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Marker holder used to identify a read-only control inventory view,
 * so click/drag events on it can be cancelled.
 */
public class ControlGuiHolder implements InventoryHolder {

    private final String targetName;

    public ControlGuiHolder(String targetName) {
        this.targetName = targetName;
    }

    public String getTargetName() {
        return targetName;
    }

    @Override
    public Inventory getInventory() {
        return null; // marker only; Bukkit tracks the real inventory internally
    }
}
