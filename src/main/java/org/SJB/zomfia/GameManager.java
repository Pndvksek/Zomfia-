package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.*;

public class GameManager {

    private static GameManager instance;

    public enum GameState { WAITING, MORNING, DAY, EVENING, VOTE, LAST_SPEECH, REVOTE, NIGHT, ENDED }

    private GameState currentState = GameState.WAITING;
    private final Set<UUID> alivePlayers    = new HashSet<>();
    private final Set<UUID> spyPlayers      = new HashSet<>();
    private final Set<UUID> infectedPlayers = new HashSet<>();
    private final Map<UUID, Set<String>> collectedEssentials = new HashMap<>();
    private UUID playerOnTrial = null;
    private int dayCount = 1;

    // ── 시민 직업 ────────────────────────────────────────
    private final Set<UUID> captainPlayers = new HashSet<>(); // 대장 (투표 2표)
    private final Set<UUID> doctorPlayers  = new HashSet<>(); // 의사 (밤 보호)
    private final Set<UUID> nursePlayers   = new HashSet<>(); // 간호사 (매일 붕대)
    private final Set<UUID> gunnerPlayers  = new HashSet<>(); // 무기병 (석궁 시작)

    // 즉사 무기를 받은 마피아
    private UUID instaKillHolder = null;

    public static GameManager getInstance() {
        if (instance == null) instance = new GameManager();
        return instance;
    }

    // ══════════════════════════════════════════════════════
    //  게임 시작
    // ══════════════════════════════════════════════════════

    public void startGame() {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.size() < 1) {
            Bukkit.broadcastMessage("§c플레이어가 부족합니다!");
            return;
        }

        resetGameData();
        dayCount = 1;

        for (Player p : online) {
            alivePlayers.add(p.getUniqueId());
            collectedEssentials.put(p.getUniqueId(), new HashSet<>());
            p.setGameMode(GameMode.ADVENTURE);
            p.getInventory().clear();
        }

        setupGameRules(false);
        setupNameTagHiding(true);

        assignRoles(online);
        notifyRoles();

        TeleportManager.getInstance().assignApartments(new ArrayList<>(alivePlayers));

        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) giveStartItems(p);
        }

        Bukkit.broadcastMessage("§6§l=== 게임 시작! Day " + dayCount + " ===");

        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            Bukkit.broadcastMessage("§e§l각자 배정된 방으로 이동합니다!");
            returnToApartments();
        }, 80L);

        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            setState(GameState.MORNING);
            PhaseManager.getInstance().startPhase(GameState.MORNING);
        }, 120L);
    }

    // 기본 아이템 지급
    private void giveStartItems(Player p) {
        UUID id = p.getUniqueId();

        // 공통: 나무 삽 + 소독약 2 + 식빵 2
        p.getInventory().addItem(new ItemStack(Material.WOODEN_SHOVEL, 1));
        p.getInventory().addItem(LootManager.disinfectant(2));
        p.getInventory().addItem(new ItemStack(Material.BREAD, 2));

        // 즉사 무기 (마피아 중 1명만)
        if (id.equals(instaKillHolder)) {
            p.getInventory().addItem(RoleManager.createInstaKillWeapon());
            p.sendMessage("§4§l[처형자의 단검]§c을 받았습니다. 낮에 1명을 즉사시킬 수 있습니다. (1회용)");
        }

        // 무기병: 석궁 + 화살 10
        if (gunnerPlayers.contains(id)) {
            p.getInventory().addItem(new ItemStack(Material.CROSSBOW, 1));
            p.getInventory().addItem(new ItemStack(Material.ARROW, 10));
        }

        // 간호사: 시작 붕대 1개
        if (nursePlayers.contains(id)) {
            p.getInventory().addItem(LootManager.bandage(1));
        }
    }

    // 역할 배정
    private void assignRoles(List<Player> online) {
        Collections.shuffle(online);
        int spyCount = Math.max(1, online.size() / 3);

        for (int i = 0; i < spyCount; i++) {
            spyPlayers.add(online.get(i).getUniqueId());
        }

        // 즉사 무기: 마피아 중 랜덤 1명
        List<UUID> spies = new ArrayList<>(spyPlayers);
        Collections.shuffle(spies);
        instaKillHolder = spies.get(0);

        // 시민 목록 셔플 → 대장/의사/간호사/무기병 순서 배정
        List<UUID> citizens = new ArrayList<>();
        for (Player p : online) {
            if (!spyPlayers.contains(p.getUniqueId())) {
                citizens.add(p.getUniqueId());
            }
        }
        Collections.shuffle(citizens);

        if (citizens.size() >= 1) captainPlayers.add(citizens.get(0));
        if (citizens.size() >= 2) doctorPlayers.add(citizens.get(1));
        if (citizens.size() >= 3) nursePlayers.add(citizens.get(2));
        if (citizens.size() >= 4) gunnerPlayers.add(citizens.get(3));
    }

    private void notifyRoles() {
        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;

            if (spyPlayers.contains(id)) {
                p.sendTitle("§4§l마피아", "§c시민을 제거하세요!", 10, 60, 20);
                p.sendMessage("§4§l당신은 마피아입니다!");
                p.sendMessage("§c밤에 §l암살 GUI§r§c로 시민 1명을 제거할 수 있습니다.");
                p.sendMessage("§c/sa <플레이어> §7— 좀비 유도 (낮)");
                p.sendMessage("§c/sc §7— 손에 든 음식 오염 (낮)");
                p.sendMessage("§c/s <메시지> §7— 마피아 전용 채팅");
            } else if (captainPlayers.contains(id)) {
                p.sendTitle("§6§l대장", "§e투표권이 2표입니다!", 10, 60, 20);
                p.sendMessage("§6§l당신은 대장입니다! (특수 시민)");
                p.sendMessage("§e투표 시 당신의 표는 §l2표§r§e로 계산됩니다.");
            } else if (doctorPlayers.contains(id)) {
                p.sendTitle("§b§l의사", "§a밤에 1명을 보호하세요!", 10, 60, 20);
                p.sendMessage("§b§l당신은 의사입니다! (특수 시민)");
                p.sendMessage("§b밤마다 §l보호 GUI§r§b로 1명을 선택하세요.");
                p.sendMessage("§b마피아의 표적과 일치하면 그 사람은 살아납니다.");
            } else if (nursePlayers.contains(id)) {
                p.sendTitle("§d§l간호사", "§a매일 붕대를 지급받습니다!", 10, 60, 20);
                p.sendMessage("§d§l당신은 간호사입니다! (특수 시민)");
                p.sendMessage("§d매일 아침 §l붕대 1개§r§d를 자동으로 지급받습니다.");
            } else if (gunnerPlayers.contains(id)) {
                p.sendTitle("§2§l무기병", "§a석궁으로 무장했습니다!", 10, 60, 20);
                p.sendMessage("§2§l당신은 무기병입니다! (특수 시민)");
                p.sendMessage("§2시작 시 §l석궁 + 화살 10개§r§2를 지급받습니다.");
            } else {
                p.sendTitle("§a§l시민", "§a탈출 재료를 모으세요!", 10, 60, 20);
                p.sendMessage("§a§l당신은 시민입니다!");
                p.sendMessage("§73개 구역에서 필수템을 모아 벙커 §bBEACON§7에 제출하세요.");
            }
        }

        if (spyPlayers.size() > 1) {
            for (UUID spyId : spyPlayers) {
                Player spy = Bukkit.getPlayer(spyId);
                if (spy == null) continue;
                for (UUID otherId : spyPlayers) {
                    if (otherId.equals(spyId)) continue;
                    Player other = Bukkit.getPlayer(otherId);
                    if (other != null) spy.sendMessage("§4동료 마피아: §c" + other.getName());
                }
            }
        }
    }

    // ══════════════════════════════════════════════════════
    //  게임 종료
    // ══════════════════════════════════════════════════════

    public void stopGame() {
        PhaseManager.getInstance().cancelCurrentTask();

        if (PhaseManager.getInstance().getBossBar() != null) {
            PhaseManager.getInstance().getBossBar().removeAll();
        }

        setupGameRules(true);
        setupNameTagHiding(false);

        LootManager.getInstance().clearAllZoneChests();
        CorpseManager.getInstance().clearCorpses();
        ZombieManager.getInstance().clearAllZombies();

        for (Player p : Bukkit.getOnlinePlayers()) {
            resetPlayer(p);
            TeleportManager.getInstance().teleportToZone(p, "로비");
        }

        setState(GameState.WAITING);
        resetGameData();

        Bukkit.broadcastMessage("§c§l게임이 중지되었습니다. 모두 초기화되었습니다.");
    }

    private void resetPlayer(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        p.getInventory().clear();
        p.getInventory().setArmorContents(null);

        for (PotionEffect effect : p.getActivePotionEffects()) {
            p.removePotionEffect(effect.getType());
        }

        try {
            p.setHealth(p.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
        } catch (Exception ignored) {
            p.setHealth(20.0);
        }
        p.setFoodLevel(20);
        p.setSaturation(20f);
        p.setFireTicks(0);
    }

    private void resetGameData() {
        alivePlayers.clear();
        spyPlayers.clear();
        captainPlayers.clear();
        doctorPlayers.clear();
        nursePlayers.clear();
        gunnerPlayers.clear();
        infectedPlayers.clear();
        collectedEssentials.clear();
        playerOnTrial = null;
        instaKillHolder = null;
        BlindBoxManager.getInstance().reset();
    }

    // ══════════════════════════════════════════════════════
    //  게임 환경 설정
    // ══════════════════════════════════════════════════════

    private void setupGameRules(boolean natural) {
        for (World world : Bukkit.getWorlds()) {
            world.setGameRule(GameRule.NATURAL_REGENERATION, natural);
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, natural);
        }
    }

    public static void setWorldTime(long time) {
        World world = Bukkit.getWorld(WorldConfig.WORLD_NAME);
        if (world != null) world.setTime(time);
    }

    private void setupNameTagHiding(boolean hide) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Team team = board.getTeam("zomfia_hidden");

        if (hide) {
            if (team == null) team = board.registerNewTeam("zomfia_hidden");
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
            for (Player p : Bukkit.getOnlinePlayers()) {
                team.addEntry(p.getName());
            }
        } else {
            if (team != null) {
                for (String entry : new HashSet<>(team.getEntries())) {
                    team.removeEntry(entry);
                }
                team.unregister();
            }
        }
    }

    // ══════════════════════════════════════════════════════
    //  진행
    // ══════════════════════════════════════════════════════

    public void returnToApartments() {
        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) TeleportManager.getInstance().teleportToApartment(p);
        }
    }

    public void nextDay() {
        dayCount++;
        BlindBoxManager.getInstance().reset();
        collectedEssentials.clear();
        playerOnTrial = null;
        Bukkit.broadcastMessage("§6§l=== Day " + dayCount + " ===");

        // 간호사: 매일 붕대 1개 지급
        for (UUID id : nursePlayers) {
            if (!alivePlayers.contains(id)) continue;
            Player nurse = Bukkit.getPlayer(id);
            if (nurse != null) {
                nurse.getInventory().addItem(LootManager.bandage(1));
                nurse.sendMessage("§d[간호사] 오늘의 붕대가 지급되었습니다.");
            }
        }

        setState(GameState.MORNING);
        PhaseManager.getInstance().startPhase(GameState.MORNING);
    }

    // ══════════════════════════════════════════════════════
    //  사망 / 승리 판정
    // ══════════════════════════════════════════════════════

    public void eliminatePlayer(UUID uuid) {
        alivePlayers.remove(uuid);
        checkWinCondition();
    }

    public void checkWinCondition() {
        long spiesAlive     = alivePlayers.stream().filter(spyPlayers::contains).count();
        long survivorsAlive = alivePlayers.stream().filter(u -> !spyPlayers.contains(u)).count();

        if (spiesAlive == 0) {
            Bukkit.broadcastMessage("§a§l=== 🎉 시민 승리! 모든 마피아가 제거되었습니다! ===");
            stopGame();
        } else if (spiesAlive >= survivorsAlive) {
            Bukkit.broadcastMessage("§4§l=== 💀 마피아 승리! 시민들이 장악되었습니다! ===");
            stopGame();
        }
    }

    // ══════════════════════════════════════════════════════
    //  필수템 / 탈출
    // ══════════════════════════════════════════════════════

    public void addEssentialItem(UUID uuid, String key) {
        collectedEssentials.computeIfAbsent(uuid, k -> new HashSet<>()).add(key);
        Player p = Bukkit.getPlayer(uuid);
        if (p == null) return;

        String itemName = switch (key) {
            case LootManager.MART_KEY     -> "§6비상 식량 팩";
            case LootManager.HOSPITAL_KEY -> "§d해독 혈청";
            case LootManager.MILITARY_KEY -> "§b군용 무전기";
            default -> key;
        };
        p.sendMessage("§a§l[필수템 획득!] " + itemName);
        int count = collectedEssentials.get(uuid).size();
        p.sendMessage("§7필수템 현황: §f" + count + " §7/ 3 §8(/escape 로 확인)");
        if (hasAllEssentials(uuid)) {
            p.sendMessage("§a§l모든 필수템을 모았습니다! 벙커 §bBEACON§a에 제출하세요!");
        }
    }

    public boolean hasAllEssentials(UUID uuid) {
        Set<String> items = collectedEssentials.getOrDefault(uuid, new HashSet<>());
        return items.contains(LootManager.MART_KEY)
                && items.contains(LootManager.HOSPITAL_KEY)
                && items.contains(LootManager.MILITARY_KEY);
    }

    public Set<String> getCollectedEssentials(UUID uuid) {
        return collectedEssentials.getOrDefault(uuid, new HashSet<>());
    }

    public void handleEscapeWin(Player player) {
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§b§l╔══════════════════════╗");
        Bukkit.broadcastMessage("§b§l  🚁  탈출 성공!");
        Bukkit.broadcastMessage("§b§l╚══════════════════════╝");
        Bukkit.broadcastMessage("§f" + player.getName() + "§b 님이 구조 신호를 전송했습니다!");
        Bukkit.broadcastMessage("§a§l시민들이 탈출에 성공했습니다!");
        for (UUID id : alivePlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.sendTitle("§b§l🚁 탈출 성공!", "§a시민 승리!", 10, 80, 20);
        }
        stopGame();
    }

    // ══════════════════════════════════════════════════════
    //  감염 시스템
    // ══════════════════════════════════════════════════════

    public void infectPlayer(UUID uuid) {
        infectedPlayers.add(uuid);
    }

    public void curePlayer(UUID uuid) {
        if (infectedPlayers.remove(uuid)) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                p.sendMessage("§a§l[치료 완료!] 감염이 치료되었습니다.");
                p.removePotionEffect(PotionEffectType.NAUSEA);
                p.removePotionEffect(PotionEffectType.WEAKNESS);
            }
        }
    }

    public boolean isInfected(UUID uuid) {
        return infectedPlayers.contains(uuid);
    }

    // ══════════════════════════════════════════════════════
    //  Getters / Setters
    // ══════════════════════════════════════════════════════

    public GameState getCurrentState()    { return currentState; }
    public void setState(GameState s)     { this.currentState = s; }
    public Set<UUID> getAlivePlayers()    { return alivePlayers; }
    public Set<UUID> getSpyPlayers()      { return spyPlayers; }
    public Set<UUID> getDoctorPlayers()   { return doctorPlayers; }
    public boolean isSpy(UUID uuid)       { return spyPlayers.contains(uuid); }
    public boolean isDoctor(UUID uuid)    { return doctorPlayers.contains(uuid); }
    public boolean isCaptain(UUID uuid)   { return captainPlayers.contains(uuid); }
    public boolean isNurse(UUID uuid)     { return nursePlayers.contains(uuid); }
    public boolean isGunner(UUID uuid)    { return gunnerPlayers.contains(uuid); }
    public boolean isAlive(UUID uuid)     { return alivePlayers.contains(uuid); }
    public int getDayCount()              { return dayCount; }
    public UUID getPlayerOnTrial()        { return playerOnTrial; }
    public void setPlayerOnTrial(UUID u)  { this.playerOnTrial = u; }
}