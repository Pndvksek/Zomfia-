package org.SJB.zomfia.phase;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.TeleportManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.BlindBoxGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class EveningPhase {
    public void onStart() {
        // 하늘을 저녁으로
        GameManager.setWorldTime(12500);

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§6§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§6§l  🌆  저녁 — 베이스캠프로 귀환!");
        Bukkit.broadcastMessage("§6§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§e오늘 있었던 일을 자유롭게 이야기하세요.");
        Bukkit.broadcastMessage("§7투표는 토론 후 별도 진행됩니다.");

        // 베이스캠프로 강제 귀환
        for (UUID id : GameManager.getInstance().getAlivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) TeleportManager.getInstance().teleportToBase(p);
        }

        // 3초 뒤 블라인드 제출 GUI 열기
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            Bukkit.broadcastMessage("§8📦 아이템 1개를 비공개로 제출하세요!");
            for (UUID id : GameManager.getInstance().getAlivePlayers()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) BlindBoxGUI.open(p);
            }
        }, 60L);

    }
}