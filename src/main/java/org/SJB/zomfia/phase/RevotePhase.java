package org.SJB.zomfia.phase;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.RevoteGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class RevotePhase {
    public void onStart() {
        UUID accused = GameManager.getInstance().getPlayerOnTrial();
        if (accused == null) return;

        Player accusedPlayer = Bukkit.getPlayer(accused);
        String name = accusedPlayer != null ? accusedPlayer.getName() : "알 수 없음";

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§4§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§4§l  🗳  재투표");
        Bukkit.broadcastMessage("§4§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§c" + name + " 님을 처형할까요?");
        Bukkit.broadcastMessage("§7피고인은 투표에 참여할 수 없습니다.");

        // 1초 뒤 GUI 오픈 (피고인 제외)
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            for (UUID id : GameManager.getInstance().getAlivePlayers()) {
                if (id.equals(accused)) continue;
                Player p = Bukkit.getPlayer(id);
                if (p != null) RevoteGUI.open(p);
            }
        }, 20L);
    }
}