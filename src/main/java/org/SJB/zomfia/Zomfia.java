package org.SJB.zomfia;

import org.SJB.zomfia.listener.CombatListener;
import org.SJB.zomfia.listener.DeathListener;
import org.SJB.zomfia.listener.EscapeListener;
import org.SJB.zomfia.listener.GUIListener;
import org.SJB.zomfia.listener.SpySkillListener;
import org.SJB.zomfia.listener.ZombieListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.SJB.zomfia.listener.HealListener;

import java.util.Set;
import java.util.UUID;

public final class Zomfia extends JavaPlugin {

    private static Zomfia instance;

    @Override
    public void onEnable() {
        instance = this;
        getLogger().info("=== Zomfia 플러그인 시작! ===");

        // 리스너 등록
        getServer().getPluginManager().registerEvents(new GUIListener(), this);
        getServer().getPluginManager().registerEvents(new ZombieListener(), this);
        getServer().getPluginManager().registerEvents(new EscapeListener(), this);
        getServer().getPluginManager().registerEvents(new DeathListener(), this);   // 사망 메시지 + 시체
        getServer().getPluginManager().registerEvents(new CombatListener(), this);  // 낮 PvP
        getServer().getPluginManager().registerEvents(new HealListener(), this);    // 회복템 + 오염 섭취  ← 추가// 낮 PvP

        // 스파이 리스너 (명령어 + 이벤트 둘 다)
        SpySkillListener spyListener = new SpySkillListener();
        getCommand("spy").setExecutor(spyListener);
        getServer().getPluginManager().registerEvents(spyListener, this);           // 오염템 손에 들면 알림

        // 좌표 자동 등록 (월드 로드 후 2초 뒤 실행)
        Bukkit.getScheduler().runTaskLater(this, WorldConfig::registerAll, 40L);

        // ── /zomfia ─────────────────────────────────────────
        getCommand("zomfia").setExecutor((sender, command, label, args) -> {
            if (args.length == 0) {
                sender.sendMessage("§e/zomfia start                  §7— 게임 시작");
                sender.sendMessage("§e/zomfia stop                   §7— 게임 중지");
                sender.sendMessage("§e/zomfia setlobby               §7— 로비 좌표 등록");
                sender.sendMessage("§e/zomfia setzone <구역>         §7— 구역 스폰 좌표 등록");
                sender.sendMessage("§e/zomfia setzone1/2 <구역>      §7— 구역 경계 등록");
                sender.sendMessage("§e/zomfia setsubmit              §7— 탈출 제출 위치 등록");
                sender.sendMessage("§e/zomfia setapt                 §7— 아파트 호실 추가");
                sender.sendMessage("§e/zomfia resetapt               §7— 아파트 호실 초기화");
                sender.sendMessage("§e/zomfia reloadcoords           §7— 좌표 자동 재등록");
                sender.sendMessage("§e/zomfia settime <페이즈> <초>  §7— 페이즈 시간 설정");
                sender.sendMessage("§e/zomfia timelist               §7— 시간 설정 확인");
                sender.sendMessage("§e/zomfia createworld <이름> <normal|flat>");
                sender.sendMessage("§e/zomfia world <이름>           §7— 월드 이동");
                return true;
            }

            switch (args[0].toLowerCase()) {

                // ── 게임 진행 ──
                case "start" -> GameManager.getInstance().startGame();
                case "stop"  -> GameManager.getInstance().stopGame();

                // ── 좌표 자동 재등록 (WorldConfig 다시 적용) ──
                case "reloadcoords" -> {
                    WorldConfig.registerAll();
                    sender.sendMessage("§a✔ 좌표를 자동 재등록했습니다.");
                }

                // ── 위치 등록 (수동, 필요시) ──
                case "setzone" -> {
                    if (!(sender instanceof Player player)) return true;
                    if (args.length < 2) { sender.sendMessage("§c/zomfia setzone <구역명>"); return true; }
                    TeleportManager.getInstance().setZoneLocation(args[1], player.getLocation());
                    sender.sendMessage("§a✔ §e" + args[1] + " §a좌표 등록 완료");
                }
                case "setlobby" -> {
                    if (!(sender instanceof Player player)) return true;
                    TeleportManager.getInstance().setZoneLocation("로비", player.getLocation());
                    sender.sendMessage("§a✔ 로비 좌표 등록 완료");
                }
                case "setsubmit" -> {
                    if (!(sender instanceof Player player)) return true;
                    TeleportManager.getInstance().setZoneLocation("탈출제출", player.getLocation());
                    sender.sendMessage("§a✔ 탈출 제출 위치 등록 완료");
                    sender.sendMessage("§7이 위치에 §bBEACON§7 블록을 설치하세요.");
                }
                case "setzone1" -> {
                    if (!(sender instanceof Player player)) return true;
                    if (args.length < 2) { sender.sendMessage("§c/zomfia setzone1 <구역명>"); return true; }
                    LootManager.getInstance().setZoneBound1(args[1], player.getLocation());
                    sender.sendMessage("§a✔ §e" + args[1] + " §a모서리1 등록 완료");
                }
                case "setzone2" -> {
                    if (!(sender instanceof Player player)) return true;
                    if (args.length < 2) { sender.sendMessage("§c/zomfia setzone2 <구역명>"); return true; }
                    LootManager.getInstance().setZoneBound2(args[1], player.getLocation());
                    sender.sendMessage("§a✔ §e" + args[1] + " §a모서리2 등록 완료");
                }

                // ── 아파트 호실 ──
                case "setapt" -> {
                    if (!(sender instanceof Player player)) return true;
                    TeleportManager.getInstance().registerApartment(player.getLocation());
                    sender.sendMessage("§a✔ 아파트 호실이 추가되었습니다.");
                }
                case "resetapt" -> {
                    TeleportManager.getInstance().resetApartments();
                    sender.sendMessage("§a✔ 아파트 호실이 모두 초기화되었습니다.");
                }

                // ── 시간 설정 ──
                case "settime" -> {
                    if (args.length < 3) {
                        sender.sendMessage("§c사용법: /zomfia settime <페이즈> <초>");
                        sender.sendMessage("§7페이즈: 파밍, 회의, 투표, 발언, 재투표");
                        sender.sendMessage("§7예시: /zomfia settime 파밍 300");
                        return true;
                    }
                    int seconds;
                    try {
                        seconds = Integer.parseInt(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendMessage("§c시간은 숫자로 입력하세요. (초 단위)");
                        return true;
                    }
                    boolean ok = PhaseManager.getInstance().setDuration(args[1], seconds);
                    if (ok) {
                        sender.sendMessage("§a✔ §e" + args[1] + " §a시간을 §f" + seconds + "초§a로 설정했습니다.");
                        sender.sendMessage("§7(다음 페이즈부터 적용됩니다)");
                    } else {
                        sender.sendMessage("§c잘못된 페이즈명 또는 시간입니다. (5~1800초)");
                        sender.sendMessage("§7페이즈: 파밍, 회의, 투표, 발언, 재투표");
                    }
                }
                case "timelist" -> {
                    sender.sendMessage("§6=== 현재 페이즈 시간 설정 ===");
                    sender.sendMessage("§7아침(구역선택): §f30초 §8(고정)");
                    sender.sendMessage("§e파밍: §f" + PhaseManager.getInstance()
                            .getDuration(GameManager.GameState.DAY) + "초");
                    sender.sendMessage("§e회의: §f" + PhaseManager.getInstance()
                            .getDuration(GameManager.GameState.EVENING) + "초");
                    sender.sendMessage("§e투표: §f" + PhaseManager.getInstance()
                            .getDuration(GameManager.GameState.VOTE) + "초");
                    sender.sendMessage("§e발언: §f" + PhaseManager.getInstance()
                            .getDuration(GameManager.GameState.LAST_SPEECH) + "초");
                    sender.sendMessage("§e재투표: §f" + PhaseManager.getInstance()
                            .getDuration(GameManager.GameState.REVOTE) + "초");
                    sender.sendMessage("§7밤: §f30초 §8(고정)");
                }

                // ── 월드 ──
                case "createworld" -> {
                    if (!(sender instanceof Player player)) return true;
                    if (args.length < 3) { sender.sendMessage("§c/zomfia createworld <이름> <normal|flat>"); return true; }
                    switch (args[2].toLowerCase()) {
                        case "normal" -> TeleportManager.getInstance().createNormalWorld(args[1], player);
                        case "flat"   -> TeleportManager.getInstance().createFlatWorld(args[1], player);
                        default -> sender.sendMessage("§c타입: normal 또는 flat");
                    }
                }
                case "world" -> {
                    if (!(sender instanceof Player player)) return true;
                    if (args.length < 2) { sender.sendMessage("§c/zomfia world <이름>"); return true; }
                    TeleportManager.getInstance().teleportToWorld(player, args[1]);
                }

                // ── 그 외 ──
                default -> sender.sendMessage("§c알 수 없는 명령어. /zomfia 로 목록 확인");
            }
            return true;
        });

        // ── /escape ──────────────────────────────────────────
        getCommand("escape").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player player)) return true;

            Set<String> collected = GameManager.getInstance()
                    .getCollectedEssentials(player.getUniqueId());

            player.sendMessage("§b=== 필수템 현황 ===");
            player.sendMessage((collected.contains(LootManager.MART_KEY)
                    ? "§a✔" : "§c✘") + " §6비상 식량 팩  §8(마트)");
            player.sendMessage((collected.contains(LootManager.HOSPITAL_KEY)
                    ? "§a✔" : "§c✘") + " §d해독 혈청     §8(병원)");
            player.sendMessage((collected.contains(LootManager.MILITARY_KEY)
                    ? "§a✔" : "§c✘") + " §b군용 무전기   §8(군사기지)");

            if (GameManager.getInstance().hasAllEssentials(player.getUniqueId())) {
                player.sendMessage("§a§l벙커의 BEACON에서 탈출 신호를 전송하세요!");
            } else {
                player.sendMessage("§7아직 §e" + (3 - collected.size()) + "개§7가 더 필요합니다.");
            }
            return true;
        });

        // ── /sa, /sc, /s ─────────────────────────────────────
        getCommand("sa").setExecutor((sender, cmd, label, args) -> {
            if (args.length == 0) { sender.sendMessage("§c/sa <플레이어명>"); return true; }
            return spyListener.onCommand(sender, cmd, "spy", new String[]{"aggro", args[0]});
        });
        getCommand("sc").setExecutor((sender, cmd, label, args) ->
                spyListener.onCommand(sender, cmd, "spy", new String[]{"contaminate"})
        );
        getCommand("s").setExecutor((sender, cmd, label, args) -> {
            if (!(sender instanceof Player player)) return true;
            if (!GameManager.getInstance().isSpy(player.getUniqueId())) {
                player.sendMessage("§c스파이만 사용 가능합니다.");
                return true;
            }
            if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) {
                player.sendMessage("§c게임 중에만 사용 가능합니다.");
                return true;
            }
            if (args.length == 0) { player.sendMessage("§c/s <메시지>"); return true; }
            String msg = String.join(" ", args);
            for (UUID spyId : GameManager.getInstance().getSpyPlayers()) {
                Player spy = Bukkit.getPlayer(spyId);
                if (spy != null) spy.sendMessage("§4[스파이] §c" + player.getName() + " §8» §f" + msg);
            }
            return true;
        });

        getLogger().info("=== 명령어: /zomfia start 로 게임 시작 ===");
    }

    @Override
    public void onDisable() {
        if (PhaseManager.getInstance().getBossBar() != null) {
            PhaseManager.getInstance().getBossBar().removeAll();
        }
        getLogger().info("=== Zomfia 플러그인 종료 ===");
    }

    public static Zomfia getInstance() { return instance; }
}