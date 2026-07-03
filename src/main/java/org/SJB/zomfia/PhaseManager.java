package org.SJB.zomfia;

import org.SJB.zomfia.phase.*;
import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public class PhaseManager {

    private static PhaseManager instance;
    private BukkitTask currentTask;
    private BossBar bossBar;

    // 수정 가능한 시간 맵 (초)
    private static final Map<GameManager.GameState, Integer> DURATION = new HashMap<>();
    static {
        DURATION.put(GameManager.GameState.MORNING,     30);  // 고정
        DURATION.put(GameManager.GameState.DAY,         360); // 조정 가능 (파밍)
        DURATION.put(GameManager.GameState.EVENING,     120); // 조정 가능 (회의)
        DURATION.put(GameManager.GameState.VOTE,        30);  // 조정 가능 (투표)
        DURATION.put(GameManager.GameState.LAST_SPEECH, 30);  // 조정 가능 (마지막발언)
        DURATION.put(GameManager.GameState.REVOTE,      30);  // 조정 가능 (재투표)
    }

    public static PhaseManager getInstance() {
        if (instance == null) instance = new PhaseManager();
        return instance;
    }

    // ── 시간 조정 메서드 ──────────────────────────────────

    // 한글 키워드 → GameState 매핑
    public static GameManager.GameState parsePhase(String keyword) {
        return switch (keyword) {
            case "파밍", "낮"        -> GameManager.GameState.DAY;
            case "회의", "저녁"      -> GameManager.GameState.EVENING;
            case "투표"             -> GameManager.GameState.VOTE;
            case "발언", "마지막발언" -> GameManager.GameState.LAST_SPEECH;
            case "재투표"           -> GameManager.GameState.REVOTE;
            default -> null;
        };
    }

    // 시간 설정
    public boolean setDuration(String keyword, int seconds) {
        GameManager.GameState state = parsePhase(keyword);
        if (state == null) return false;
        if (seconds < 5 || seconds > 1800) return false; // 5초~30분 제한
        DURATION.put(state, seconds);
        return true;
    }

    // 현재 설정값 조회
    public int getDuration(GameManager.GameState state) {
        return DURATION.getOrDefault(state, 60);
    }

    // 전체 시간 목록 (조정 가능한 것만)
    public Map<GameManager.GameState, Integer> getAllDurations() {
        return DURATION;
    }

    // ── 페이즈 시작 ──────────────────────────────────────

    public void startPhase(GameManager.GameState state) {
        cancelCurrentTask();

        String barTitle = switch (state) {
            case MORNING     -> "§e☀ 아침 — 구역을 선택하세요";
            case DAY         -> "§a🌿 낮 — 파밍 중";
            case EVENING     -> "§6🌆 저녁 — 자유 토론";
            case VOTE        -> "§c🗳 투표 — 추방할 플레이어를 선택하세요";
            case LAST_SPEECH -> "§e⏳ 마지막 발언";
            case REVOTE      -> "§4🗳 재투표 — 처형할까요?";
            case NIGHT       -> "§8🌙 밤 — 심판의 시간";
            default          -> "§f대기 중";
        };

        BarColor barColor = switch (state) {
            case MORNING     -> BarColor.YELLOW;
            case DAY         -> BarColor.GREEN;
            case EVENING     -> BarColor.PURPLE;
            case VOTE        -> BarColor.RED;
            case LAST_SPEECH -> BarColor.YELLOW;
            case REVOTE      -> BarColor.RED;
            case NIGHT       -> BarColor.RED;
            default          -> BarColor.WHITE;
        };

        if (bossBar == null) {
            bossBar = Bukkit.createBossBar(barTitle, barColor, BarStyle.SEGMENTED_10);
        } else {
            bossBar.setTitle(barTitle);
            bossBar.setColor(barColor);
            bossBar.setVisible(true);
        }

        for (UUID id : GameManager.getInstance().getAlivePlayers()) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) bossBar.addPlayer(p);
        }

        // NIGHT는 NightPhase가 직접 타이밍 관리
        if (state == GameManager.GameState.NIGHT) {
            new NightPhase().onStart();
            return;
        }

        switch (state) {
            case MORNING     -> new MorningPhase().onStart();
            case DAY         -> new DayPhase().onStart();
            case EVENING     -> new EveningPhase().onStart();
            case VOTE        -> new VotePhase().onStart();
            case LAST_SPEECH -> new LastSpeechPhase().onStart();
            case REVOTE      -> new RevotePhase().onStart();
            default -> {}
        }

        int duration = DURATION.getOrDefault(state, 60);
        AtomicInteger timeLeft = new AtomicInteger(duration);
        final String finalTitle = barTitle;

        currentTask = Bukkit.getScheduler().runTaskTimer(Zomfia.getInstance(), () -> {
            int t = timeLeft.getAndDecrement();
            if (t <= 0) {
                advancePhase(state);
                return;
            }
            bossBar.setProgress(Math.max(0.0, (double) t / duration));
            bossBar.setTitle(finalTitle + " §f| §e" + t + "초");
            if (t <= 10) bossBar.setColor(BarColor.RED);
        }, 0L, 20L);
    }

    private void advancePhase(GameManager.GameState current) {
        cancelCurrentTask();
        GameManager.GameState next = switch (current) {
            case MORNING -> GameManager.GameState.DAY;
            case DAY     -> GameManager.GameState.EVENING;
            case EVENING -> GameManager.GameState.VOTE;
            case VOTE    -> {
                UUID mostVoted = org.SJB.zomfia.gui.VoteGUI.getMostVoted();
                if (mostVoted != null) {
                    GameManager.getInstance().setPlayerOnTrial(mostVoted);
                    yield GameManager.GameState.LAST_SPEECH;
                } else {
                    GameManager.getInstance().setPlayerOnTrial(null);
                    yield GameManager.GameState.NIGHT;
                }
            }
            case LAST_SPEECH -> GameManager.GameState.REVOTE;
            case REVOTE      -> GameManager.GameState.NIGHT;
            default          -> GameManager.GameState.WAITING;
        };
        if (next != GameManager.GameState.MORNING && next != GameManager.GameState.WAITING) {
            GameManager.getInstance().setState(next);
            startPhase(next);
        }
    }

    public void cancelCurrentTask() {
        if (currentTask != null && !currentTask.isCancelled()) currentTask.cancel();
        if (bossBar != null) bossBar.setVisible(false);
    }

    public BossBar getBossBar() { return bossBar; }
}