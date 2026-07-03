package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.entity.Player;

public class ZombieListener implements Listener {

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (GameManager.getInstance().getCurrentState() != GameManager.GameState.DAY) return;
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        // 이동 유형별 어그로 반경
        double radius = player.isSneaking() ? 3.0 : player.isSprinting() ? 18.0 : 8.0;

        // 반경 내 좀비 어그로
        player.getWorld()
                .getNearbyEntities(player.getLocation(), radius, radius, radius)
                .stream()
                .filter(e -> e instanceof Zombie)
                .map(e -> (Zombie) e)
                .forEach(z -> z.setTarget(player));
    }
}