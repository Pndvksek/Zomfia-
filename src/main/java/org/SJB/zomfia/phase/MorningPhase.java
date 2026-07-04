package org.SJB.zomfia.phase;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.TeleportManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.ZoneSelectGUI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class MorningPhase {
    public void onStart() {
        GameManager.setWorldTime(0);
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§e§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§e§l  ☀  Day " +
                GameManager.getInstance().getDayCount() + " — 아침이 밝았습니다");
        Bukkit.broadcastMessage("§e§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§e파밍 구역을 선택하세요. 30초 후 자동 이동합니다!");

        ZoneSelectGUI.clearChoices();

        for (UUID id : GameManager.getInstance().getAlivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(),
                        () -> ZoneSelectGUI.open(p), 20L);
            }
        }

        // 25초 후 미선택자 랜덤 배정
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            String[] zones = {"마트", "병원", "군사기지"};
            for (UUID id : GameManager.getInstance().getAlivePlayers()) {
                if (ZoneSelectGUI.getChoice(id).equals("미선택")) {
                    String zone = zones[(int)(Math.random() * zones.length)];
                    ZoneSelectGUI.recordChoice(id, zone);
                    Player p = Bukkit.getPlayer(id);
                    if (p != null) p.sendMessage("§c시간 초과! §e" + zone + "§c으로 랜덤 배정됩니다.");
                }
            }
        }, 25 * 20L);
    }

    // 낮 페이즈 시작 시 호출 — 구역 경계 내 랜덤 위치로 텔레포트
    public static void teleportAll() {
        for (UUID id : GameManager.getInstance().getAlivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            String zone = ZoneSelectGUI.getChoice(id);
            // 랜덤 스폰 (경계 미설정이면 고정 스폰으로 폴백)
            TeleportManager.getInstance().teleportToZoneRandom(p, zone);
        }
    }
}