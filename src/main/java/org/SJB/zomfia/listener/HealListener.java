package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.LootManager;
import org.SJB.zomfia.RoleManager;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class HealListener implements Listener {

    // ── 회복템 우클릭 사용 ────────────────────────────────
    @EventHandler
    public void onUseHealItem(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return; // 메인핸드만 (중복 방지)

        Player player = event.getPlayer();
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        ItemStack item = player.getInventory().getItemInMainHand();
        int heal = LootManager.getHealAmount(item);
        if (heal <= 0) return;

        event.setCancelled(true);

        double max;
        try {
            max = player.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
        } catch (Exception e) {
            max = 20.0;
        }

        if (player.getHealth() >= max) {
            player.sendMessage("§7체력이 이미 가득 찼습니다.");
            return;
        }

        // 회복 적용
        double newHealth = Math.min(max, player.getHealth() + heal);
        player.setHealth(newHealth);

        // 아이템 1개 소모
        item.setAmount(item.getAmount() - 1);

        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.5f);
        player.sendMessage("§a✚ 체력을 회복했습니다. §7("
                + (int)(newHealth / 2) + " / " + (int)(max / 2) + " 하트)");
    }

    // ── 오염템 섭취 → 허기 디버프 ─────────────────────────
    @EventHandler
    public void onEatTrapItem(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (!RoleManager.isTrapItem(item)) return;

        // 허기 II 30초 + 메스꺼움 10초
        player.addPotionEffect(new PotionEffect(PotionEffectType.HUNGER, 30 * 20, 1));
        player.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 10 * 20, 0));
        player.sendMessage("§2§o속이 이상하다... 뭔가 잘못 먹은 것 같다.");
    }
}