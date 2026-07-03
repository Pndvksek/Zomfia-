package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class BlindBoxManager {

    private static BlindBoxManager instance;

    // 제출된 아이템 (공개 전까지 섞임)
    private final List<ItemStack> submittedItems = new ArrayList<>();
    // 제출한 플레이어 UUID (중복 제출 방지용, 공개 안 함)
    private final Set<UUID> submittedPlayers = new HashSet<>();

    public static BlindBoxManager getInstance() {
        if (instance == null) instance = new BlindBoxManager();
        return instance;
    }

    // 아이템 제출
    public boolean submit(UUID uuid, ItemStack item) {
        if (submittedPlayers.contains(uuid)) {
            return false; // 이미 제출함
        }
        submittedPlayers.add(uuid);
        submittedItems.add(item.clone());

        int total = GameManager.getInstance().getAlivePlayers().size();
        // 익명으로 제출 현황만 공개
        Bukkit.broadcastMessage("§8[블라인드] 익명의 생존자가 제출했습니다. §7("
                + submittedPlayers.size() + "/" + total + ")");
        return true;
    }

    // 밤에 결과 공개
    public void reveal() {
        Collections.shuffle(submittedItems); // 제출 순서 섞기

        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§6§l╔═══ 📦 공용 상자 공개 ═══╗");

        long trapCount = 0;
        for (ItemStack item : submittedItems) {
            boolean isTrap = RoleManager.isTrapItem(item);
            if (isTrap) trapCount++;

            String name = (item.hasItemMeta() && item.getItemMeta().hasDisplayName())
                    ? item.getItemMeta().getDisplayName()
                    : item.getType().name();

            String line = isTrap
                    ? "§c  ⚠ " + name + " §8[오염됨!]"
                    : "§a  ✔ " + name;
            Bukkit.broadcastMessage(line);
        }

        Bukkit.broadcastMessage("§6§l╚════════════════════╝");
        Bukkit.broadcastMessage("");

        if (trapCount > 0) {
            Bukkit.broadcastMessage("§c§l⚠ 오염된 물품 " + trapCount + "개 발견!");
            Bukkit.broadcastMessage("§c스파이가 잠입해 있습니다. 누구를 믿을 수 있나요?");
        } else {
            Bukkit.broadcastMessage("§a이번 제출에는 이상한 물품이 없었습니다.");
        }
    }

    public boolean hasSubmitted(UUID uuid) { return submittedPlayers.contains(uuid); }
    public int getSubmitCount() { return submittedPlayers.size(); }

    public void reset() {
        submittedItems.clear();
        submittedPlayers.clear();
    }
}