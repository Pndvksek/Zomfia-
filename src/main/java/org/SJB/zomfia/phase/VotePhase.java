package org.SJB.zomfia.phase;

import org.SJB.zomfia.BlindBoxManager;
import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.VoteGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class VotePhase {
    public void onStart() {
        // 1. 블라인드 박스 공개
        BlindBoxManager.getInstance().reveal();

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§6§l제출된 아이템을 확인하세요! §7(10초 후 투표 시작)");

        // 2. 10초 확인 시간 후 투표 GUI
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            if (GameManager.getInstance().getCurrentState() != GameManager.GameState.VOTE) return;

            Bukkit.broadcastMessage("");
            Bukkit.broadcastMessage("§c§l╔══════════════════════╗");
            Bukkit.broadcastMessage("§c§l  🗳  투표 시작!");
            Bukkit.broadcastMessage("§c§l╚══════════════════════╝");
            Bukkit.broadcastMessage("§c의심스러운 플레이어에게 투표하세요.");
            Bukkit.broadcastMessage("§7기권하려면 창을 그냥 닫으세요.");

            for (UUID id : GameManager.getInstance().getAlivePlayers()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) VoteGUI.open(p);
            }
        }, 10 * 20L); // 10초
    }
}