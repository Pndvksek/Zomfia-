package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class BlindBoxManager {

    private static BlindBoxManager instance;

    private final List<ItemStack> submittedItems = new ArrayList<>();
    private final Set<UUID> submittedPlayers = new HashSet<>();

    public static BlindBoxManager getInstance() {
        if (instance == null) instance = new BlindBoxManager();
        return instance;
    }

    // 아이템 제출
    public boolean submit(UUID uuid, ItemStack item) {
        if (submittedPlayers.contains(uuid)) {
            return false;
        }
        submittedPlayers.add(uuid);
        submittedItems.add(item.clone());

        int total = GameManager.getInstance().getAlivePlayers().size();
        Bukkit.broadcastMessage("§8[블라인드] 익명의 생존자가 제출했습니다. §7("
                + submittedPlayers.size() + "/" + total + ")");
        return true;
    }

    // 공개 — 채팅 발표 + 공용 상자 투입
    public void reveal() {
        Bukkit.broadcastMessage("");
        Bukkit.broadcastMessage("§6§l=== 📦 블라인드 박스 공개 ===");

        if (submittedItems.isEmpty()) {
            Bukkit.broadcastMessage("§7제출된 아이템이 없습니다...");
            return;
        }

        Collections.shuffle(submittedItems);

        for (ItemStack item : submittedItems) {
            String name = (item.hasItemMeta() && item.getItemMeta().hasDisplayName())
                    ? item.getItemMeta().getDisplayName()
                    : "§f" + item.getType().name();
            Bukkit.broadcastMessage("§7 - " + name + " §8x" + item.getAmount());
        }

        Bukkit.broadcastMessage("§e회의장 공용 상자에서 확인하고 가져가세요!");

        depositItems(submittedItems);
    }

    // ── 아이템을 공용 상자에 넣기 (공개용, 사망자 소지품도 사용) ──
    public void depositItems(Collection<ItemStack> items) {
        World world = Bukkit.getWorld(WorldConfig.WORLD_NAME);
        if (world == null) return;

        List<Chest> chests = getSharedChests(world);
        if (chests.isEmpty()) {
            Bukkit.getConsoleSender().sendMessage(
                    "§c[Zomfia] 공용 상자를 찾을 수 없습니다! (1255,65,2588~2589 확인)");
            return;
        }

        int chestIdx = 0;
        for (ItemStack item : items) {
            Chest chest = chests.get(chestIdx % chests.size());
            HashMap<Integer, ItemStack> leftover = chest.getInventory().addItem(item.clone());
            if (!leftover.isEmpty() && chests.size() > 1) {
                chests.get((chestIdx + 1) % chests.size())
                        .getInventory().addItem(leftover.values().toArray(new ItemStack[0]));
            }
            chestIdx++;
        }
    }

    // 공용 상자 비우기
    public void clearSharedChests() {
        World world = Bukkit.getWorld(WorldConfig.WORLD_NAME);
        if (world == null) return;
        for (Chest chest : getSharedChests(world)) {
            chest.getInventory().clear();
        }
    }

    private List<Chest> getSharedChests(World world) {
        List<Chest> chests = new ArrayList<>();
        int[][] coords = {
                {WorldConfig.SHARED_CHEST_X, WorldConfig.SHARED_CHEST_Y, WorldConfig.SHARED_CHEST_Z1},
                {WorldConfig.SHARED_CHEST_X, WorldConfig.SHARED_CHEST_Y, WorldConfig.SHARED_CHEST_Z2}
        };
        for (int[] c : coords) {
            Block block = world.getBlockAt(c[0], c[1], c[2]);
            if (block.getState() instanceof Chest chest) {
                chests.add(chest);
            }
        }
        return chests;
    }

    public static boolean isSharedChest(Location loc) {
        if (loc.getWorld() == null) return false;
        if (!loc.getWorld().getName().equals(WorldConfig.WORLD_NAME)) return false;
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        return x == WorldConfig.SHARED_CHEST_X
                && y == WorldConfig.SHARED_CHEST_Y
                && (z == WorldConfig.SHARED_CHEST_Z1 || z == WorldConfig.SHARED_CHEST_Z2);
    }

    public boolean hasSubmitted(UUID uuid) {
        return submittedPlayers.contains(uuid);
    }

    public void reset() {
        submittedItems.clear();
        submittedPlayers.clear();
        clearSharedChests();
    }
}