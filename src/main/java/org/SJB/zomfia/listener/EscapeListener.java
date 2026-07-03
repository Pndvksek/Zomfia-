package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.WorldConfig;
import org.SJB.zomfia.gui.EscapeSubmitGUI;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

public class EscapeListener implements Listener {

    @EventHandler
    public void onClickSubmitBlock(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;

        // 제출 블록 좌표 확인
        Location loc = block.getLocation();
        if (loc.getBlockX() != WorldConfig.SUBMIT_X
                || loc.getBlockY() != WorldConfig.SUBMIT_Y
                || loc.getBlockZ() != WorldConfig.SUBMIT_Z) return;
        if (loc.getWorld() == null
                || !loc.getWorld().getName().equals(WorldConfig.WORLD_NAME)) return;

        Player player = event.getPlayer();

        // 게임 중 + 생존자만
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.WAITING) return;
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        event.setCancelled(true);

        // 필수템 3개 다 모았는지 확인 후 제출 GUI
        if (GameManager.getInstance().hasAllEssentials(player.getUniqueId())) {
            EscapeSubmitGUI.open(player);
        } else {
            player.sendMessage("§c필수템이 부족합니다. §7(/escape 로 현황 확인)");
        }
    }
}