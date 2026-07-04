package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.LootManager;
import org.SJB.zomfia.WorldConfig;
import org.SJB.zomfia.ZombieManager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class ZombieListener implements Listener {

    // ── 몹 스폰 제어 ──────────────────────────────────────
    // 게임 월드: 좀비만 허용, 좀비 자연 스폰은 파밍 구역 안에서만
    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        // 게임 월드만 제어 (다른 월드는 그대로)
        if (event.getLocation().getWorld() == null) return;
        if (!event.getLocation().getWorld().getName().equals(WorldConfig.WORLD_NAME)) return;

        // 좀비가 아닌 몹은 전부 차단 (몬스터, 동물, 박쥐 등)
        if (!(event.getEntity() instanceof Zombie zombie)) {
            event.setCancelled(true);
            return;
        }

        // 좀비: 스폰 원인 확인
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();

        // 플러그인이 소환한 좀비(CUSTOM)는 어디서든 허용
        if (reason == CreatureSpawnEvent.SpawnReason.CUSTOM) {
            ZombieManager.getInstance().buffZombie(zombie);
            return;
        }

        // 자연 스폰 등 나머지: 파밍 구역 안에서만 허용
        if (!LootManager.getInstance().isInsideAnyZone(event.getLocation())) {
            event.setCancelled(true);
            return;
        }

        // 구역 안 자연 스폰 좀비 → 강화 적용
        ZombieManager.getInstance().buffZombie(zombie);
    }

    // ── 좀비 햇빛 연소 차단 (게임 월드) ────────────────────
    // 어떤 경로로 스폰된 좀비든 낮에 불타지 않음
    @EventHandler
    public void onZombieCombust(EntityCombustEvent event) {
        // 용암/마그마 등 블록에 의한 불은 정상 처리
        if (event instanceof EntityCombustByBlockEvent) return;
        // 화염 검/화살 등 엔티티에 의한 불도 정상 처리
        if (event instanceof EntityCombustByEntityEvent) return;

        // 여기 도달 = 햇빛 연소
        if (!(event.getEntity() instanceof Zombie)) return;
        if (event.getEntity().getWorld() == null) return;
        if (!event.getEntity().getWorld().getName().equals(WorldConfig.WORLD_NAME)) return;

        // 햇빛 연소 취소
        event.setCancelled(true);
    }

    // ── 이동 소음 → 좀비 어그로 ──────────────────────────
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        GameManager.GameState state = GameManager.getInstance().getCurrentState();

        if (state != GameManager.GameState.DAY && state != GameManager.GameState.NIGHT) return;
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        // 이동 유형별 어그로 반경 (블록)
        double radius = player.isSneaking() ? 3.0
                : player.isSprinting() ? 18.0 : 8.0;

        player.getWorld()
                .getNearbyEntities(player.getLocation(), radius, radius, radius)
                .stream()
                .filter(e -> e instanceof Zombie)
                .map(e -> (Zombie) e)
                .filter(z -> z.getTarget() == null)
                .forEach(z -> z.setTarget(player));
    }

    // ── 떼로 몰려오기 ────────────────────────────────────
    @EventHandler
    public void onZombieTarget(EntityTargetLivingEntityEvent event) {
        if (event.getEntity() instanceof Zombie zombie
                && event.getTarget() instanceof Player player) {
            if (GameManager.getInstance().isAlive(player.getUniqueId())) {
                ZombieManager.getInstance().triggerHorde(zombie, player);
            }
        }
    }

    // ── 좀비에게 맞으면 감염 ─────────────────────────────
    @EventHandler
    public void onZombieAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Zombie)) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        GameManager.getInstance().infectPlayer(player.getUniqueId());

        player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 0));
        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 100, 0));
        player.sendMessage("§2§l[감염!] §7좀비에게 물렸습니다. 해독 혈청이 필요합니다!");
    }
}