package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.RoleManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;

public class CombatListener implements Listener {

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof Player attacker)) return;

        GameManager.GameState state = GameManager.getInstance().getCurrentState();

        // 낮이 아니면 PvP 전면 차단
        if (state != GameManager.GameState.DAY) {
            event.setCancelled(true);
            return;
        }

        // 게임 외 대상 차단
        if (!GameManager.getInstance().isAlive(victim.getUniqueId())
                || !GameManager.getInstance().isAlive(attacker.getUniqueId())) {
            event.setCancelled(true);
            return;
        }

        // ── 처형자의 단검 (마피아 즉사 무기) ──────────────
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (RoleManager.isInstaKillWeapon(hand)
                && GameManager.getInstance().isSpy(attacker.getUniqueId())) {

            event.setCancelled(true); // 일반 데미지 대신 직접 처리

            // 무기 소멸 (1회용)
            hand.setAmount(0);
            attacker.sendMessage("§4단검이 임무를 마치고 부서졌습니다...");

            // 즉사 → DeathListener가 시체/아이템/관전자 처리
            victim.setHealth(0.0);
            return;
        }

        // ── 낮 일반 PvP는 차단 (즉사 무기만 유효) ─────────
        event.setCancelled(true);
        attacker.sendMessage("§7일반 공격으로는 사람을 해칠 수 없습니다.");
    }
}