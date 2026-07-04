package org.SJB.zomfia.listener;

import org.SJB.zomfia.BlindBoxManager;
import org.SJB.zomfia.CorpseManager;
import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.Zomfia;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.ArrayList;
import java.util.List;

public class DeathListener implements Listener {

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (GameManager.getInstance().getCurrentState()
                == GameManager.GameState.WAITING) return;

        Player player = event.getEntity();

        // 기본 사망 메시지 숨김
        event.setDeathMessage(null);

        // 게임 참가자가 아니면 여기까지만
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        // ── 사인 판별 → 익명 방송 ──────────────────────
        boolean byZombie = false;
        if (player.getLastDamageCause() instanceof EntityDamageByEntityEvent dmg) {
            if (dmg.getDamager() instanceof Zombie) byZombie = true;
        }

        if (byZombie) {
            Bukkit.broadcastMessage("§4§l☠ 누군가 좀비에게 목숨을 잃었습니다...");
        } else {
            Bukkit.broadcastMessage("§4§l☠ 누군가 목숨을 잃었습니다...");
        }

        // ── 시체 생성 (닉네임 머리 허수아비) ────────────
        CorpseManager.getInstance().spawnCorpse(player);

        // ── 드롭 아이템 → 공용 상자로 이동 ──────────────
        List<org.bukkit.inventory.ItemStack> drops = new ArrayList<>(event.getDrops());
        event.getDrops().clear(); // 바닥 드롭 방지
        if (!drops.isEmpty()) {
            BlindBoxManager.getInstance().depositItems(drops);
            Bukkit.broadcastMessage("§7사망자의 소지품이 회의장 공용 상자로 옮겨졌습니다.");
        }

        // ── 사망 처리: 관전자 전환 + 승리 판정 ──────────
        GameManager.getInstance().eliminatePlayer(player.getUniqueId());

        // 1틱 후 강제 리스폰 → 관전자 모드
        Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
            if (player.isOnline()) {
                player.spigot().respawn();
                player.setGameMode(GameMode.SPECTATOR);
                player.sendTitle("§c§l사망", "§7관전자가 되었습니다", 10, 60, 20);
            }
        }, 1L);
    }
}