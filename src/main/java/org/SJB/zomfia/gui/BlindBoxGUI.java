package org.SJB.zomfia.gui;

import org.SJB.zomfia.BlindBoxManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public class BlindBoxGUI {

    public static final String GUI_TITLE = "§8📦 블라인드 제출 — 아이템 클릭";

    public static void open(Player player) {
        if (BlindBoxManager.getInstance().hasSubmitted(player.getUniqueId())) {
            player.sendMessage("§a이미 제출 완료했습니다!");
            return;
        }

        // 9칸 GUI — 안내만 표시, 실제 제출은 아래 인벤토리 클릭
        Inventory gui = Bukkit.createInventory(null, 9, GUI_TITLE);

        // 안내 아이템 (가운데)
        ItemStack guide = new ItemStack(Material.PAPER);
        ItemMeta guideMeta = guide.getItemMeta();
        guideMeta.setDisplayName("§e📋 제출 방법");
        guideMeta.setLore(Arrays.asList(
                "§7아래 §e본인 인벤토리§7에서",
                "§7제출할 아이템을 §a클릭§7하세요.",
                "",
                "§c제출된 아이템 1개는 밤에 모두에게 공개됩니다!",
                "§7신중하게 고르세요."
        ));
        guide.setItemMeta(guideMeta);
        gui.setItem(4, guide);

        // 양옆 장식 (선택)
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta();
        paneMeta.setDisplayName("§8 ");
        pane.setItemMeta(paneMeta);
        for (int i : new int[]{0, 1, 2, 3, 5, 6, 7, 8}) {
            gui.setItem(i, pane);
        }

        player.openInventory(gui);
    }
}