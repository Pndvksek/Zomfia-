package org.SJB.zomfia.phase;

import org.SJB.zomfia.LootManager;
import org.bukkit.Bukkit;
import org.SJB.zomfia.ZombieManager;

public class DayPhase {
    public void onStart() {
        // 선택한 구역으로 텔레포트
        MorningPhase.teleportAll();

        // 구역 안 모든 상자 자동 채우기
        LootManager.getInstance().fillAllZones();
        // 파밍 구역에 좀비 자동 스폰
        ZombieManager.getInstance().spawnDailyZombies();

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§a§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§a§l  🌿  낮 — 파밍을 시작합니다!");
        Bukkit.broadcastMessage("§a§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§7⚠ 달리면 좀비가 옵니다. 조용히 움직이세요.");
        Bukkit.broadcastMessage("§b무전기 부품을 찾아 탈출을 준비하세요!");

    }
}