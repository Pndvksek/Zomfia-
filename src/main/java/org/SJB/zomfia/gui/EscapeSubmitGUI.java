package org.SJB.zomfia.gui;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.LootManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

public class EscapeSubmitGUI {

    public static final String GUI_TITLE = "§b🚁 탈출 구조 신호 전송";
    public static final int SUBMIT_SLOT  = 4;

    public static void open(Player player) {
        UUID uuid = player.getUniqueId();
        Set<String> collected = GameManager.getInstance().getCollectedEssentials(uuid);
        boolean canSubmit = GameManager.getInstance().hasAllEssentials(uuid);

        Inventory gui = Bukkit.createInventory(null, 9, GUI_TITLE);

        // 슬롯 0 — 마트 필수템 현황
        gui.setItem(0, statusItem(
                Material.COOKED_BEEF, "§6비상 식량 팩", "§7마트에서 획득",
                collected.contains(LootManager.MART_KEY)
        ));
        // 슬롯 1 — 병원 필수템 현황
        gui.setItem(1, statusItem(
                Material.GOLDEN_APPLE, "§d해독 혈청", "§7병원에서 획득",
                collected.contains(LootManager.HOSPITAL_KEY)
        ));
        // 슬롯 2 — 군사기지 필수템 현황
        gui.setItem(2, statusItem(
                Material.REPEATER, "§b군용 무전기", "§7군사기지에서 획득",
                collected.contains(LootManager.MILITARY_KEY)
        ));

        // 슬롯 4 — 제출/잠금 버튼
        if (canSubmit) {
            ItemStack btn = new ItemStack(Material.BEACON);
            ItemMeta meta = btn.getItemMeta();
            meta.setDisplayName("§a§l✔ 구조 신호 전송!");
            meta.setLore(Arrays.asList("§7필수템 3종을 사용합니다", "§e클릭하면 구조 헬기를 호출합니다!"));
            btn.setItemMeta(meta);
            gui.setItem(SUBMIT_SLOT, btn);
        } else {
            int remaining = 3 - collected.size();
            ItemStack btn = new ItemStack(Material.BARRIER);
            ItemMeta meta = btn.getItemMeta();
            meta.setDisplayName("§c필수템 부족 (" + collected.size() + " / 3)");
            meta.setLore(Arrays.asList(
                    "§7아직 §e" + remaining + "개§7가 더 필요합니다",
                    "§7각 구역 상자에서 필수템을 찾으세요"
            ));
            btn.setItemMeta(meta);
            gui.setItem(SUBMIT_SLOT, btn);
        }

        player.openInventory(gui);
    }

    private static ItemStack statusItem(Material mat, String name,
                                        String zone, boolean obtained) {
        ItemStack item = new ItemStack(obtained ? mat : Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName((obtained ? "§a✔ " : "§c✘ ") + name);
        meta.setLore(Arrays.asList(zone, obtained ? "§a보유 중" : "§c미획득"));
        item.setItemMeta(meta);
        return item;
    }
}