package org.SJB.zomfia.listener;

import org.SJB.zomfia.CorpseManager;
import org.SJB.zomfia.GameManager;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class CombatListener implements Listener {

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof Player attacker)) return;

        GameManager.GameState state = GameManager.getInstance().getCurrentState();

        // 낮이 아니면 PvP 차단
        if (state != GameManager.GameState.DAY) {
            event.setCancelled(true);
            attacker.sendMessage("§c낮 시간에만 공격할 수 있습니다!");
            return;
        }

        // 게임 외 플레이어는 무시
        if (!GameManager.getInstance().isAlive(victim.getUniqueId())) {
            event.setCancelled(true);
        }
    }
}