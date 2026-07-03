package org.SJB.zomfia;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class RoleManager {

    private static final NamespacedKey TRAP_KEY =
            new NamespacedKey(Zomfia.getInstance(), "trap_item");
    private static final NamespacedKey SPY_KEY =
            new NamespacedKey(Zomfia.getInstance(), "spy_item");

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

    // 오염 아이템 — 이름을 건드리지 않고 태그만 몰래 부착
    // → 생존자 눈에는 바닐라 아이템과 100% 동일하게 보임
    public static ItemStack makeTrapItem(ItemStack item, String displayName) {
        ItemMeta meta = item.getItemMeta();
        // displayName 설정 안 함! (이름 바꾸면 바닐라와 달라져서 티남)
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
}