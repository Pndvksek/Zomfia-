package org.SJB.zomfia.gui;

import org.SJB.zomfia.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class VoteGUI {

    public static final String GUI_TITLE = "§c투표 — 추방할 플레이어 선택";
    private static final Map<UUID, UUID> votes = new HashMap<>();

    public static void open(Player voter) {
        Set<UUID> alive = GameManager.getInstance().getAlivePlayers();
        int size = (int) Math.ceil(alive.size() / 9.0) * 9;
        if (size == 0) size = 9;

        Inventory gui = Bukkit.createInventory(null, size, GUI_TITLE);

        int slot = 0;
        for (UUID id : alive) {
            Player target = Bukkit.getPlayer(id);
            if (target == null) continue;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(target);
            meta.setDisplayName("§c" + target.getName() + " 추방");
            meta.setLore(List.of("§7클릭하여 투표"));
            skull.setItemMeta(meta);
            gui.setItem(slot++, skull);
        }

        voter.openInventory(gui);
    }

    public static void castVote(UUID voter, UUID target) {
        votes.put(voter, target);
        Player voterPlayer = Bukkit.getPlayer(voter);
        Player targetPlayer = Bukkit.getPlayer(target);
        if (voterPlayer != null && targetPlayer != null) {
            voterPlayer.sendMessage("§e" + targetPlayer.getName() + "에게 투표했습니다.");
        }
    }

    public static UUID getMostVoted() {
        if (votes.isEmpty()) return null;
        Map<UUID, Integer> count = new HashMap<>();
        for (UUID target : votes.values()) count.merge(target, 1, Integer::sum);
        return count.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    // 투표 여부 확인 (GUIListener 재오픈 조건에서 사용)
    public static boolean hasVoted(UUID uuid) {
        return votes.containsKey(uuid);
    }

    public static void resetVotes() {
        votes.clear();
    }
}