package org.SJB.zomfia.gui;

import org.SJB.zomfia.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RevoteGUI {

    public static final String GUI_TITLE   = "§4재투표 — 처형할까요?";
    public static final int EXECUTE_SLOT   = 2; // 처형 버튼
    public static final int PARDON_SLOT    = 6; // 사면 버튼

    private static final Map<UUID, Boolean> votes = new HashMap<>();

    public static void open(Player voter) {
        Inventory gui = Bukkit.createInventory(null, 9, GUI_TITLE);

        // 처형 버튼 (빨간 양털)
        ItemStack execBtn = new ItemStack(Material.RED_WOOL);
        ItemMeta execMeta = execBtn.getItemMeta();
        execMeta.setDisplayName("§c§l처형");
        execMeta.setLore(List.of("§7이 플레이어를 처형하는데 동의합니다"));
        execBtn.setItemMeta(execMeta);
        gui.setItem(EXECUTE_SLOT, execBtn);

        // 사면 버튼 (초록 양털)
        ItemStack pardonBtn = new ItemStack(Material.GREEN_WOOL);
        ItemMeta pardonMeta = pardonBtn.getItemMeta();
        pardonMeta.setDisplayName("§a§l사면");
        pardonMeta.setLore(List.of("§7이 플레이어를 사면합니다"));
        pardonBtn.setItemMeta(pardonMeta);
        gui.setItem(PARDON_SLOT, pardonBtn);

        // 가운데 — 피고인 머리
        UUID accused = GameManager.getInstance().getPlayerOnTrial();
        if (accused != null) {
            Player accusedPlayer = Bukkit.getPlayer(accused);
            if (accusedPlayer != null) {
                ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
                SkullMeta skullMeta = (SkullMeta) skull.getItemMeta();
                skullMeta.setOwningPlayer(accusedPlayer);
                skullMeta.setDisplayName("§e피고인: §f" + accusedPlayer.getName());
                skullMeta.setLore(List.of("§7마지막 발언을 들었습니까?"));
                skull.setItemMeta(skullMeta);
                gui.setItem(4, skull);
            }
        }

        voter.openInventory(gui);
    }

    public static void castVote(UUID voter, boolean execute) {
        votes.put(voter, execute);
        Player p = Bukkit.getPlayer(voter);
        if (p != null) {
            p.sendMessage(execute ? "§c처형에 투표했습니다." : "§a사면에 투표했습니다.");
        }
    }

    // 처형 찬성 > 사면이면 true
    public static boolean shouldExecute() {
        if (votes.isEmpty()) return false;
        long execCount   = votes.values().stream().filter(v -> v).count();
        long pardonCount = votes.values().stream().filter(v -> !v).count();
        return execCount > pardonCount;
    }

    public static void resetVotes() { votes.clear(); }
}