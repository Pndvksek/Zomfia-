package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;

import java.util.HashMap;
import java.util.Map;

public class ZombieManager {

    private static ZombieManager instance;

    // ── 밸런스 수치 ──────────────────────────────────────
    public static double ZOMBIE_HEALTH = 40.0;
    public static double ZOMBIE_SPEED  = 0.28;
    public static double ZOMBIE_DAMAGE = 7.0;
    public static double ZOMBIE_FOLLOW = 40.0;
    public static double HORDE_RADIUS  = 12.0;

    // ── 구역별 스폰 수 (매일 이 수로 리셋) ────────────────
    private static final Map<String, Integer> ZONE_ZOMBIE_COUNT = new HashMap<>();
    static {
        ZONE_ZOMBIE_COUNT.put("군사기지", 15);
        ZONE_ZOMBIE_COUNT.put("마트",     8);
        ZONE_ZOMBIE_COUNT.put("병원",     10);
    }

    public static ZombieManager getInstance() {
        if (instance == null) instance = new ZombieManager();
        return instance;
    }

    // ── 좀비 강화 ────────────────────────────────────────
    public void buffZombie(Zombie zombie) {
        zombie.setShouldBurnInDay(false);
        zombie.setBaby(false);

        try {
            zombie.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(ZOMBIE_HEALTH);
            zombie.setHealth(ZOMBIE_HEALTH);
            zombie.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED).setBaseValue(ZOMBIE_SPEED);
            zombie.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE).setBaseValue(ZOMBIE_DAMAGE);
            zombie.getAttribute(Attribute.GENERIC_FOLLOW_RANGE).setBaseValue(ZOMBIE_FOLLOW);
        } catch (Throwable ignored) {
        }
    }

    // ── 떼로 몰려오기 ────────────────────────────────────
    public void triggerHorde(Zombie source, Player target) {
        Location loc = source.getLocation();
        for (Entity e : loc.getWorld().getNearbyEntities(loc,
                HORDE_RADIUS, HORDE_RADIUS, HORDE_RADIUS)) {
            if (e instanceof Zombie nearby && nearby.getTarget() == null) {
                nearby.setTarget(target);
            }
        }
    }

    // ── 소환 ─────────────────────────────────────────────
    public Zombie spawnBuffedZombie(Location loc) {
        Zombie zombie = (Zombie) loc.getWorld().spawnEntity(loc, EntityType.ZOMBIE);
        buffZombie(zombie);
        return zombie;
    }

    public void spawnZombiesAt(Location center, int count, double spreadRadius) {
        for (int i = 0; i < count; i++) {
            double dx = (Math.random() - 0.5) * 2 * spreadRadius;
            double dz = (Math.random() - 0.5) * 2 * spreadRadius;
            Location spawnLoc = center.clone().add(dx, 0, dz);
            spawnLoc.setY(center.getWorld().getHighestBlockYAt(spawnLoc) + 1);
            spawnBuffedZombie(spawnLoc);
        }
    }

    // ── 매일 좀비 리셋 스폰 (낮 시작 시 호출) ─────────────
    // 기존 좀비 전부 제거 → 새로 스폰 (누적 방지, 매일 일정 수)
    public void spawnDailyZombies() {
        int removed = clearAllZombies();

        int total = 0;
        for (Map.Entry<String, Integer> entry : ZONE_ZOMBIE_COUNT.entrySet()) {
            total += spawnZombiesInZone(entry.getKey(), entry.getValue());
        }
        Bukkit.getConsoleSender().sendMessage(
                "[Zomfia] 좀비 리셋: 기존 " + removed + "마리 제거 → 새로 " + total + "마리 스폰");
    }

    public int spawnZombiesInZone(String zone, int count) {
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            Location loc = LootManager.getInstance().getRandomLocationInZone(zone);
            if (loc != null) {
                spawnBuffedZombie(loc);
                spawned++;
            }
        }
        return spawned;
    }

    // ── 게임 월드 좀비 전부 제거 ─────────────────────────
    public int clearAllZombies() {
        World world = Bukkit.getWorld(WorldConfig.WORLD_NAME);
        if (world == null) return 0;

        int count = 0;
        for (Zombie zombie : world.getEntitiesByClass(Zombie.class)) {
            zombie.remove();
            count++;
        }
        return count;
    }
}