package org.SJB.zomfia.phase;

import org.SJB.zomfia.CorpseManager;
import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.PhaseManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.AssassinateGUI;
import org.SJB.zomfia.gui.ProtectGUI;
import org.SJB.zomfia.gui.RevoteGUI;
import org.SJB.zomfia.gui.VoteGUI;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.UUID;

public class NightPhase {

    // 밤 페이즈 길이 (초)
    private static final int NIGHT_DURATION = 40;

    public void onStart() {
        // BossBar 설정
        if (PhaseManager.getInstance().getBossBar() != null) {
            PhaseManager.getInstance().getBossBar().setTitle("§8🌙 밤 — 아파트에서 휴식");
            PhaseManager.getInstance().getBossBar().setColor(BarColor.PURPLE);
            PhaseManager.getInstance().getBossBar().setVisible(true);
        }

        // 1. 낮 투표 처형 결과 처리
        handleExecutionResult();
        // 처형으로 게임이 끝났으면 중단
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;

        // 2. 모두 아파트로 귀환
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§8§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§8§l  🌙  밤이 찾아왔습니다");
        Bukkit.broadcastMessage("§8§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§7모두 아파트로 돌아갑니다.");

        GameManager.getInstance().returnToApartments();

        // 3. 마피아에게 암살 GUI, 의사에게 보호 GUI
        AssassinateGUI.reset();
        ProtectGUI.reset();

        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;
            for (UUID id : GameManager.getInstance().getAlivePlayers()) {
                Player p = Bukkit.getPlayer(id);
                if (p == null) continue;

                if (GameManager.getInstance().isSpy(id)) {
                    p.sendMessage("§4§l[밤] 암살할 시민을 선택하세요.");
                    AssassinateGUI.open(p);
                } else if (GameManager.getInstance().isDoctor(id)) {
                    p.sendMessage("§b§l[밤] 보호할 사람을 선택하세요.");
                    ProtectGUI.open(p);
                } else {
                    p.sendMessage("§7§o당신은 방에서 알리바이를 정리합니다...");
                }
            }
        }, 40L);

        // 4. 밤 시간 종료 후 결과 처리
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(),
                this::resolveNight, NIGHT_DURATION * 20L);
    }

    // 낮 투표 → 재투표 처형 결과 처리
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

    // 밤 행동 결과 처리 (암살 vs 보호)
    private void resolveNight() {
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;

        UUID target = AssassinateGUI.getTarget();
        UUID protectedId = ProtectGUI.getProtectedTarget();

        if (target == null) {
            Bukkit.broadcastMessage("§7이번 밤은 조용히 지나갔습니다...");
            proceedToNextDay();
            return;
        }

        Player targetPlayer = Bukkit.getPlayer(target);
        String name = targetPlayer != null ? targetPlayer.getName() : "누군가";

        // 의사 보호 성공 여부
        if (target.equals(protectedId)) {
            Bukkit.broadcastMessage("§b§l누군가 밤사이 공격받았지만, 의사의 도움으로 살아남았습니다!");
            if (targetPlayer != null) {
                targetPlayer.sendTitle("§b§l보호받았습니다!", "§7의사가 당신을 살렸습니다", 10, 60, 20);
            }
        } else {
            // 암살 성공
            assassinate(targetPlayer, name);
            GameManager.getInstance().eliminatePlayer(target);
        }

        AssassinateGUI.reset();
        ProtectGUI.reset();
        proceedToNextDay();
    }

    // 암살 연출 (화면 암전 + 시체)
    private void assassinate(Player victim, String name) {
        if (victim != null) {
            // 죽은 자리(방)에 시체 남기기
            CorpseManager.getInstance().spawnCorpse(victim);

            victim.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 1));
            victim.sendTitle("§4§l당신은 살해당했습니다", "§7밤사이 누군가에게...", 10, 60, 20);
            victim.playSound(victim.getLocation(), Sound.ENTITY_WITHER_DEATH, 1f, 0.5f);
            Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(),
                    () -> victim.setGameMode(GameMode.SPECTATOR), 60L);
        }
        // 전체 공지 (누가 죽였는지는 비공개)
        Bukkit.broadcastMessage("§4§l☠ 아침이 밝자, " + name + " 님이 사망한 채 발견되었습니다.");
    }

    private void proceedToNextDay() {
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;
            GameManager.getInstance().nextDay();
        }, 60L);
    }
}