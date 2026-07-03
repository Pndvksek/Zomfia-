package org.SJB.zomfia.phase;

import org.SJB.zomfia.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

public class LastSpeechPhase {
    public void onStart() {
        UUID accused = GameManager.getInstance().getPlayerOnTrial();
        if (accused == null) return;

        Player accusedPlayer = Bukkit.getPlayer(accused);
        String name = accusedPlayer != null ? accusedPlayer.getName() : "알 수 없음";

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§e§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§e§l  ⏳  마지막 발언");
        Bukkit.broadcastMessage("§e§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§f" + name + "§e 님의 마지막 발언 시간입니다.");
        Bukkit.broadcastMessage("§730초 동안 채팅으로 자신을 변호하세요.");
        Bukkit.broadcastMessage("§7이후 처형 여부 재투표가 진행됩니다.");

        if (accusedPlayer != null) {
            accusedPlayer.sendTitle(
                    "§e§l⏳ 마지막 발언",
                    "§f채팅으로 자신을 변호하세요!",
                    10, 60, 20
            );
            accusedPlayer.sendMessage("§e§l당신의 마지막 발언 시간입니다!");
            accusedPlayer.sendMessage("§7지금 채팅으로 무슨 말이든 할 수 있습니다.");
        }
    }
}