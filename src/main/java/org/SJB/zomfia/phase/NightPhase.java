package org.SJB.zomfia.phase;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.PhaseManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.RevoteGUI;
import org.SJB.zomfia.gui.VoteGUI;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Player;

import java.util.UUID;

public class NightPhase {

    private static final int NIGHT_DURATION = 30; // 밤 길이 (초)

    public void onStart() {
        if (PhaseManager.getInstance().getBossBar() != null) {
            PhaseManager.getInstance().getBossBar().setTitle("§8🌙 밤 — 아파트에서 휴식");
            PhaseManager.getInstance().getBossBar().setColor(BarColor.PURPLE);
            PhaseManager.getInstance().getBossBar().setVisible(true);
        }

        // 1. 낮 투표 처형 결과 처리
        handleExecutionResult();

        // 2. 모두 아파트로 귀환
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§8§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§8§l  🌙  밤이 찾아왔습니다");
        Bukkit.broadcastMessage("§8§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§7모두 아파트로 돌아가 휴식합니다.");
        Bukkit.broadcastMessage("§7§o오늘 있었던 일을 정리하세요...");

        GameManager.getInstance().returnToApartments();

        // 3. 밤 종료 후 다음 날
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;
            GameManager.getInstance().nextDay();
        }, NIGHT_DURATION * 20L);
    }

    private void handleExecutionResult() {
        UUID accused = GameManager.getInstance().getPlayerOnTrial();
        if (accused == null) {
            VoteGUI.resetVotes();
            RevoteGUI.resetVotes();
            return;
        }

        boolean execute = RevoteGUI.shouldExecute();
        Player executedPlayer = Bukkit.getPlayer(accused);
        String name = executedPlayer != null ? executedPlayer.getName() : "알 수 없음";

        if (execute) {
            boolean wasSpy = GameManager.getInstance().isSpy(accused);
            Bukkit.broadcastMessage("§c§l⚔ " + name + " 이(가) 처형되었습니다!");
            Bukkit.broadcastMessage("§7역할: " + (wasSpy ? "§4마피아" : "§a시민"));
            if (executedPlayer != null) {
                executedPlayer.setGameMode(GameMode.SPECTATOR);
                executedPlayer.sendTitle("§c§l처형됨", "§7관전자 모드로 전환됩니다", 10, 60, 20);
                executedPlayer.playSound(executedPlayer.getLocation(),
                        Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1f, 1f);
            }
            GameManager.getInstance().eliminatePlayer(accused);
        } else {
            Bukkit.broadcastMessage("§a§l" + name + " 이(가) 사면되었습니다.");
        }

        VoteGUI.resetVotes();
        RevoteGUI.resetVotes();
        GameManager.getInstance().setPlayerOnTrial(null);
    }
}