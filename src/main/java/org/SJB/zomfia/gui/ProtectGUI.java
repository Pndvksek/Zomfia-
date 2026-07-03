package org.SJB.zomfia.gui;

import org.SJB.zomfia.GameManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ProtectGUI {

    public static final String GUI_TITLE = "§b💊 보호 대상 선택";
    private static UUID protectedTarget = null;

    public static void open(Player doctor) {
        Set<UUID> alive = GameManager.getInstance().getAlivePlayers();
        int size = (int) Math.ceil(alive.size() / 9.0) * 9;
        if (size == 0) size = 9;

        Inventory gui = Bukkit.createInventory(null, size, GUI_TITLE);

        int slot = 0;
        for (UUID id : alive) {
            Player target = Bukkit.getPlayer(id);
            if (target == null) continue;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(target);
            meta.setDisplayName("§b" + target.getName() + " 보호");
            meta.setLore(List.of("§7오늘 밤 이 사람을 마피아로부터 지킵니다"));
            skull.setItemMeta(meta);
            gui.setItem(slot++, skull);
        }
        doctor.openInventory(gui);
    }

    public static void setProtect(UUID doctor, UUID target) {
        protectedTarget = target;
        Player doctorPlayer = Bukkit.getPlayer(doctor);
        Player targetPlayer = Bukkit.getPlayer(target);
        if (doctorPlayer != null && targetPlayer != null) {
            doctorPlayer.sendMessage("§b" + targetPlayer.getName() + "을(를) 오늘 밤 보호합니다.");
        }
    }

    public static UUID getProtectedTarget() { return protectedTarget; }
    public static void reset() { protectedTarget = null; }
}