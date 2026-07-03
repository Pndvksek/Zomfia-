package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.util.EulerAngle;

import java.util.ArrayList;
import java.util.List;

public class CorpseManager {

    private static CorpseManager instance;

    // 생성된 시체(갑옷 거치대) 목록 — 게임 종료 시 제거용
    private final List<ArmorStand> corpses = new ArrayList<>();

    public static CorpseManager getInstance() {
        if (instance == null) instance = new CorpseManager();
        return instance;
    }

    // 죽은 자리에 시체 생성
    public void spawnCorpse(Player player) {
        Location loc = player.getLocation().clone();
        loc.setY(loc.getY() + 0.1);

        ArmorStand corpse = (ArmorStand) loc.getWorld()
                .spawnEntity(loc, EntityType.ARMOR_STAND);

        // 쓰러진 모습 연출
        corpse.setVisible(false);          // 거치대 본체 숨김
        corpse.setGravity(false);          // 공중 고정 안 함 (바닥에)
        corpse.setBasePlate(false);        // 받침대 제거
        corpse.setArms(true);              // 팔 표시
        corpse.setSmall(false);
        corpse.setMarker(false);           // 충돌 박스 유지 (밟고 지나가게 하려면 true)
        corpse.setInvulnerable(true);      // 파괴 불가
        corpse.customName(net.kyori.adventure.text.Component.text(
                "§c☠ " + player.getName() + "의 시체"));
        corpse.setCustomNameVisible(true);

        // 쓰러진 자세 (뒤로 누운 모습)
        corpse.setHeadPose(new EulerAngle(Math.toRadians(-90), 0, 0));

        // 플레이어 머리 씌우기
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta skullMeta) {
            skullMeta.setOwningPlayer(player);
            head.setItemMeta(skullMeta);
        }
        EntityEquipment eq = corpse.getEquipment();
        if (eq != null) {
            eq.setHelmet(head);
            // 죽을 때 입고 있던 갑옷도 시체에 입히기 (선택)
            eq.setChestplate(player.getInventory().getChestplate());
            eq.setLeggings(player.getInventory().getLeggings());
            eq.setBoots(player.getInventory().getBoots());
        }

        corpses.add(corpse);

        // 죽은 자리에 핏자국 효과 (선택 — 파티클)
        loc.getWorld().spawnParticle(
                org.bukkit.Particle.BLOCK,
                loc, 30, 0.3, 0.1, 0.3,
                Material.REDSTONE_BLOCK.createBlockData());
    }

    // 모든 시체 제거 (게임 종료 시)
    public void clearCorpses() {
        for (ArmorStand corpse : corpses) {
            if (corpse != null && !corpse.isDead()) {
                corpse.remove();
            }
        }
        corpses.clear();
    }
}