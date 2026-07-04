package org.SJB.zomfia;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

public class RoleManager {

    private static final NamespacedKey TRAP_KEY =
            new NamespacedKey(Zomfia.getInstance(), "trap_item");
    private static final NamespacedKey SPY_KEY =
            new NamespacedKey(Zomfia.getInstance(), "spy_item");
    private static final NamespacedKey INSTA_KILL_KEY =
            new NamespacedKey(Zomfia.getInstance(), "insta_kill");

    public static boolean isTrapItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(TRAP_KEY, PersistentDataType.BYTE);
    }

    public static boolean isSpyItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(SPY_KEY, PersistentDataType.BYTE);
    }

    // 오염 아이템 — 이름 안 붙이고 태그만 (바닐라와 동일하게 보임)
    public static ItemStack makeTrapItem(ItemStack item, String displayName) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(TRAP_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static ItemStack makeSpyItem(ItemStack item, String displayName) {
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§4§l[스파이 전용] §r" + displayName);
        meta.getPersistentDataContainer().set(SPY_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    // ── 처형자의 단검 (마피아 1회용 즉사 무기) ────────────

    public static ItemStack createInstaKillWeapon() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD, 1);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§4§l[처형자의 단검]");
        meta.setLore(Arrays.asList(
                "§7한 번 휘두르면 상대는 즉사한다.",
                "§c사용 후 부서진다. (1회용)",
                "§8낮 시간에만 사용 가능"
        ));
        meta.getPersistentDataContainer().set(INSTA_KILL_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isInstaKillWeapon(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(INSTA_KILL_KEY, PersistentDataType.BYTE);
    }
}