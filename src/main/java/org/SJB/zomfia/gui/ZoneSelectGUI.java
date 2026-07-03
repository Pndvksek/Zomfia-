package org.SJB.zomfia.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ZoneSelectGUI {

    public static final String GUI_TITLE = "§6파밍 구역 선택";
    private static final Map<UUID, String> playerChoices = new HashMap<>();

    public static void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, 9, GUI_TITLE);
        gui.setItem(2, makeItem(Material.CHEST,      "§e마트",  List.of("§7식량과 생활용품이 많습니다")));
        gui.setItem(4, makeItem(Material.RED_BED,    "§c병원",  List.of("§7의약품과 치료 아이템이 있습니다")));
        gui.setItem(6, makeItem(Material.IRON_BLOCK, "§7군사기지",  List.of("§7무기와 군사 장비가 있습니다")));
        player.openInventory(gui);
    }

    private static ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static void recordChoice(UUID uuid, String zone) {
        playerChoices.put(uuid, zone);
    }

    // "미선택" 이 기본값 — GUIListener 재오픈 조건에서 사용
    public static String getChoice(UUID uuid) {
        return playerChoices.getOrDefault(uuid, "미선택");
    }

    public static void clearChoices() {
        playerChoices.clear();
    }
}