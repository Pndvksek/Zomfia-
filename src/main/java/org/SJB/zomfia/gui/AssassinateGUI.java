package org.SJB.zomfia.gui;

import org.SJB.zomfia.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.*;

public class AssassinateGUI {

    public static final String GUI_TITLE = "§4🔪 암살 대상 선택";

    // 마피아들의 투표 (마피아 UUID → 대상 UUID)
    private static final Map<UUID, UUID> assassinVotes = new HashMap<>();

    public static void open(Player spy) {
        Set<UUID> alive = GameManager.getInstance().getAlivePlayers();
        int size = (int) Math.ceil(alive.size() / 9.0) * 9;
        if (size == 0) size = 9;

        Inventory gui = Bukkit.createInventory(null, size, GUI_TITLE);

        int slot = 0;
        for (UUID id : alive) {
            // 마피아 동료는 대상에서 제외
            if (GameManager.getInstance().isSpy(id)) continue;
            Player target = Bukkit.getPlayer(id);
            if (target == null) continue;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(target);
            meta.setDisplayName("§c" + target.getName() + " 암살");
            meta.setLore(List.of("§7클릭하여 암살 대상 지정"));
            skull.setItemMeta(meta);
            gui.setItem(slot++, skull);
        }
        spy.openInventory(gui);
    }

    public static void castVote(UUID spy, UUID target) {
        assassinVotes.put(spy, target);
        Player spyPlayer = Bukkit.getPlayer(spy);
        Player targetPlayer = Bukkit.getPlayer(target);
        if (spyPlayer != null && targetPlayer != null) {
            spyPlayer.sendMessage("§4" + targetPlayer.getName() + "을(를) 암살 대상으로 지정했습니다.");
            // 다른 마피아에게도 공유
            for (UUID otherId : GameManager.getInstance().getSpyPlayers()) {
                if (otherId.equals(spy)) continue;
                Player other = Bukkit.getPlayer(otherId);
                if (other != null) {
                    other.sendMessage("§4[마피아] " + spyPlayer.getName()
                            + " 님이 §c" + targetPlayer.getName() + "§4을(를) 지목했습니다.");
                }
            }
        }
    }

    // 최다 득표 대상 반환 (없으면 null)
    public static UUID getTarget() {
        if (assassinVotes.isEmpty()) return null;
        Map<UUID, Integer> count = new HashMap<>();
        for (UUID target : assassinVotes.values()) count.merge(target, 1, Integer::sum);
        return count.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    public static void reset() { assassinVotes.clear(); }
}