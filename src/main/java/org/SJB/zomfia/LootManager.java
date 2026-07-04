package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

public class LootManager {

    private static LootManager instance;
    private static final Random random = new Random();

    private static final String[] ZONES = {"마트", "병원", "군사기지"};

    // ── 필수템 키 ────────────────────────────────────────
    public static final String MART_KEY     = "mart_essential";
    public static final String HOSPITAL_KEY = "hospital_essential";
    public static final String MILITARY_KEY = "military_essential";

    // ── 회복템 키 (PDC에 회복량 HP 저장) ─────────────────
    public static final String HEAL_KEY = "heal_item";

    private final Map<String, Location[]> zoneBounds = new HashMap<>();

    record LootItem(ItemStack item, String name, double chance) {}

    private static final Map<String, List<LootItem>> ZONE_LOOT = new HashMap<>();

    // static 블록 대신 첫 사용 시 초기화 (회복템 생성에 플러그인 인스턴스 필요)
    private static boolean lootInitialized = false;

    private static void initLoot() {
        if (lootInitialized) return;
        lootInitialized = true;

        ZONE_LOOT.put("마트", Arrays.asList(
                new LootItem(item(Material.BREAD, 3),        "식빵",         0.70),
                new LootItem(item(Material.APPLE, 2),        "사과",         0.60),
                new LootItem(item(Material.RABBIT_STEW, 1),  "통조림 스튜",  0.35),
                new LootItem(item(Material.COOKIE, 2),       "에너지바",     0.50),
                new LootItem(item(Material.MILK_BUCKET, 1),  "우유",         0.25),
                new LootItem(item(Material.STICK, 2),        "부러진 막대",  0.50),
                new LootItem(item(Material.PAPER, 1),        "영수증",       0.40)
        ));

        ZONE_LOOT.put("병원", Arrays.asList(
                new LootItem(disinfectant(2),                "소독약",       0.60),
                new LootItem(bandage(1),                     "붕대",         0.45),
                new LootItem(medkit(1),                      "응급 키트",    0.12),
                new LootItem(item(Material.SUGAR, 3),        "포도당",       0.50),
                new LootItem(item(Material.PAPER, 2),        "찢어진 차트",  0.50),
                new LootItem(item(Material.FEATHER, 1),      "깃털",         0.30)
        ));

        ZONE_LOOT.put("군사기지", Arrays.asList(
                new LootItem(item(Material.IRON_SWORD, 1),       "군용 나이프",  0.25),
                new LootItem(item(Material.CROSSBOW, 1),         "군용 석궁",    0.15),
                new LootItem(item(Material.ARROW, 3),         "화살",    0.15),
                new LootItem(item(Material.IRON_CHESTPLATE, 1),  "방탄 조끼",    0.20),
                new LootItem(item(Material.COOKED_PORKCHOP, 1),  "전투식량",     0.40),
                new LootItem(item(Material.TORCH, 4),            "전술 손전등",  0.55),
                new LootItem(item(Material.GUNPOWDER, 2),        "화약",         0.40),
                new LootItem(item(Material.PAPER, 1),            "작전 문서",    0.50),
                new LootItem(item(Material.GRAVEL, 4),           "모래주머니",   0.45)
        ));
    }

    public static LootManager getInstance() {
        if (instance == null) instance = new LootManager();
        return instance;
    }

    // ══════════════════════════════════════════════════════
    //  회복 아이템 생성/판별
    // ══════════════════════════════════════════════════════

    // 소독약 — 2하트(4HP) 회복
    public static ItemStack disinfectant(int amount) {
        return createHealItem(Material.GLOWSTONE_DUST, "§f소독약", 4, amount,
                Arrays.asList("§7우클릭으로 사용", "§a체력 +2하트"));
    }

    // 붕대 — 4하트(8HP) 회복
    public static ItemStack bandage(int amount) {
        return createHealItem(Material.PAPER, "§f붕대", 8, amount,
                Arrays.asList("§7우클릭으로 사용", "§a체력 +4하트"));
    }

    // 응급 키트 — 전체 회복
    public static ItemStack medkit(int amount) {
        return createHealItem(Material.WHITE_DYE, "§f응급 키트", 40, amount,
                Arrays.asList("§7우클릭으로 사용", "§a체력 전체 회복"));
    }

    private static ItemStack createHealItem(Material mat, String name,
                                            int healHp, int amount, List<String> lore) {
        ItemStack item = new ItemStack(mat, amount);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(
                new NamespacedKey(Zomfia.getInstance(), HEAL_KEY),
                PersistentDataType.INTEGER, healHp);
        item.setItemMeta(meta);
        return item;
    }

    // 회복량 반환 (회복템 아니면 0)
    public static int getHealAmount(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 0;
        Integer heal = item.getItemMeta().getPersistentDataContainer()
                .get(new NamespacedKey(Zomfia.getInstance(), HEAL_KEY),
                        PersistentDataType.INTEGER);
        return heal == null ? 0 : heal;
    }

    // ══════════════════════════════════════════════════════
    //  구역 경계
    // ══════════════════════════════════════════════════════

    public void setZoneBound1(String zone, Location loc) {
        Location[] bounds = zoneBounds.getOrDefault(zone, new Location[2]);
        bounds[0] = loc.clone();
        zoneBounds.put(zone, bounds);
        logZone(zone, "모서리1", loc);
    }

    public void setZoneBound2(String zone, Location loc) {
        Location[] bounds = zoneBounds.getOrDefault(zone, new Location[2]);
        bounds[1] = loc.clone();
        zoneBounds.put(zone, bounds);
        logZone(zone, "모서리2", loc);
    }

    private void logZone(String zone, String label, Location loc) {
        Bukkit.getConsoleSender().sendMessage("[Zomfia] " + zone + " " + label + " 등록: "
                + (int)loc.getX() + ", " + (int)loc.getY() + ", " + (int)loc.getZ());
    }

    public Location[] getZoneBoundsForSpawn(String zone) {
        return zoneBounds.get(zone);
    }
    // ── 구역 판정 (좀비 스폰 제한용) ─────────────────────

    // 해당 위치가 파밍 구역(마트/병원/군사기지) 안인지
    public boolean isInsideAnyZone(Location loc) {
        for (String zone : ZONES) {
            if (isInsideZone(zone, loc)) return true;
        }
        return false;
    }

    public boolean isInsideZone(String zone, Location loc) {
        Location[] bounds = zoneBounds.get(zone);
        if (bounds == null || bounds[0] == null || bounds[1] == null) return false;
        if (loc.getWorld() == null || bounds[0].getWorld() == null) return false;
        if (!loc.getWorld().equals(bounds[0].getWorld())) return false;

        int minX = Math.min((int)bounds[0].getX(), (int)bounds[1].getX());
        int maxX = Math.max((int)bounds[0].getX(), (int)bounds[1].getX());
        int minY = Math.min((int)bounds[0].getY(), (int)bounds[1].getY());
        int maxY = Math.max((int)bounds[0].getY(), (int)bounds[1].getY());
        int minZ = Math.min((int)bounds[0].getZ(), (int)bounds[1].getZ());
        int maxZ = Math.max((int)bounds[0].getZ(), (int)bounds[1].getZ());

        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    // 구역 안 랜덤 위치 반환 (좀비 자동 스폰용, 실패 시 null)
    public Location getRandomLocationInZone(String zone) {
        Location[] bounds = zoneBounds.get(zone);
        if (bounds == null || bounds[0] == null || bounds[1] == null) return null;
        World world = bounds[0].getWorld();
        if (world == null) return null;

        int minX = Math.min((int)bounds[0].getX(), (int)bounds[1].getX());
        int maxX = Math.max((int)bounds[0].getX(), (int)bounds[1].getX());
        int minY = Math.min((int)bounds[0].getY(), (int)bounds[1].getY());
        int maxY = Math.max((int)bounds[0].getY(), (int)bounds[1].getY());
        int minZ = Math.min((int)bounds[0].getZ(), (int)bounds[1].getZ());
        int maxZ = Math.max((int)bounds[0].getZ(), (int)bounds[1].getZ());

        // 최대 20번 시도해서 설 수 있는 자리 찾기
        for (int attempt = 0; attempt < 20; attempt++) {
            int x = minX + random.nextInt(Math.max(1, maxX - minX + 1));
            int z = minZ + random.nextInt(Math.max(1, maxZ - minZ + 1));

            for (int y = maxY; y >= minY; y--) {
                Block floor = world.getBlockAt(x, y - 1, z);
                Block feet  = world.getBlockAt(x, y, z);
                Block head  = world.getBlockAt(x, y + 1, z);
                if (floor.getType().isSolid()
                        && !feet.getType().isSolid()
                        && !head.getType().isSolid()) {
                    return new Location(world, x + 0.5, y, z + 0.5);
                }
            }
        }
        return null;
    }

    // ══════════════════════════════════════════════════════
    //  상자 채우기 / 비우기
    // ══════════════════════════════════════════════════════

    public void fillAllZones() {
        initLoot();
        for (String zone : ZONES) fillZoneChests(zone);
    }

    public void fillZoneChests(String zone) {
        initLoot();
        List<Block> chests = getZoneChests(zone);
        if (chests == null) return;
        for (Block block : chests) fillChest(block, zone);
        Bukkit.getConsoleSender().sendMessage(
                "[Zomfia] " + zone + " 상자 " + chests.size() + "개 채움 완료");
    }

    public void clearAllZoneChests() {
        for (String zone : ZONES) clearZoneChests(zone);
    }

    public void clearZoneChests(String zone) {
        List<Block> chests = getZoneChests(zone);
        if (chests == null) return;
        for (Block block : chests) {
            if (block.getState() instanceof Chest chest) {
                chest.getInventory().clear();
            }
        }
        Bukkit.getConsoleSender().sendMessage(
                "[Zomfia] " + zone + " 상자 " + chests.size() + "개 비움 완료");
    }

    private List<Block> getZoneChests(String zone) {
        Location[] bounds = zoneBounds.get(zone);
        if (bounds == null || bounds[0] == null || bounds[1] == null) {
            Bukkit.getConsoleSender().sendMessage(
                    "[Zomfia] " + zone + " 경계 미설정. /zomfia setzone1/2 사용");
            return null;
        }
        return findChestsInBounds(bounds[0], bounds[1]);
    }

    private List<Block> findChestsInBounds(Location loc1, Location loc2) {
        List<Block> result = new ArrayList<>();
        World world = loc1.getWorld();
        if (world == null) return result;

        int minX = Math.min((int)loc1.getX(), (int)loc2.getX());
        int minY = Math.min((int)loc1.getY(), (int)loc2.getY());
        int minZ = Math.min((int)loc1.getZ(), (int)loc2.getZ());
        int maxX = Math.max((int)loc1.getX(), (int)loc2.getX());
        int maxY = Math.max((int)loc1.getY(), (int)loc2.getY());
        int maxZ = Math.max((int)loc1.getZ(), (int)loc2.getZ());

        long volume = (long)(maxX-minX) * (maxY-minY) * (maxZ-minZ);
        if (volume > 5_000_000) {
            Bukkit.getConsoleSender().sendMessage("[Zomfia] 경고: 구역이 너무 큽니다. (" + volume + ")");
            return result;
        }
        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++) {
                    Block b = world.getBlockAt(x, y, z);
                    if (b.getState() instanceof Chest) result.add(b);
                }
        return result;
    }

    private void fillChest(Block block, String zone) {
        if (!(block.getState() instanceof Chest chest)) return;
        Inventory inv = chest.getInventory();
        inv.clear();

        List<LootItem> pool = ZONE_LOOT.getOrDefault(zone, new ArrayList<>());
        List<ItemStack> toPlace = new ArrayList<>();
        for (LootItem loot : pool) {
            if (random.nextDouble() < loot.chance()) toPlace.add(loot.item().clone());
        }
        Collections.shuffle(toPlace);
        for (ItemStack item : toPlace) {
            int slot = random.nextInt(27);
            if (inv.getItem(slot) != null) {
                for (int i = 0; i < 27; i++) {
                    if (inv.getItem(i) == null) { slot = i; break; }
                }
            }
            if (inv.getItem(slot) == null) inv.setItem(slot, item);
        }

        if (random.nextDouble() < 0.12) addZoneEssential(inv, zone);
    }

    private void addZoneEssential(Inventory inv, String zone) {
        ItemStack essential = switch (zone) {
            case "마트" -> createEssential(
                    Material.COOKED_BEEF, "§6§l[비상 식량 팩]",
                    Arrays.asList("§7탈출에 필요한 비상 식량입니다", "§e마트에서만 발견됩니다"),
                    MART_KEY);
            case "병원" -> createEssential(
                    Material.GOLDEN_APPLE, "§d§l[해독 혈청]",
                    Arrays.asList("§7좀비 바이러스 해독제입니다", "§e병원에서만 발견됩니다"),
                    HOSPITAL_KEY);
            case "군사기지" -> createEssential(
                    Material.REPEATER, "§b§l[군용 무전기]",
                    Arrays.asList("§7구조 신호를 전송할 수 있습니다", "§e군사기지에서만 발견됩니다"),
                    MILITARY_KEY);
            default -> null;
        };
        if (essential == null) return;
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) { inv.setItem(i, essential); return; }
        }
    }

    private ItemStack createEssential(Material mat, String name,
                                      List<String> lore, String key) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(
                new NamespacedKey(Zomfia.getInstance(), key),
                PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    // ── 필수템 판별 ──────────────────────────────────────

    public static boolean isMartEssential(ItemStack item)     { return hasKey(item, MART_KEY); }
    public static boolean isHospitalEssential(ItemStack item) { return hasKey(item, HOSPITAL_KEY); }
    public static boolean isMilitaryEssential(ItemStack item) { return hasKey(item, MILITARY_KEY); }

    public static String getEssentialKey(ItemStack item) {
        if (isMartEssential(item))     return MART_KEY;
        if (isHospitalEssential(item)) return HOSPITAL_KEY;
        if (isMilitaryEssential(item)) return MILITARY_KEY;
        return null;
    }

    private static boolean hasKey(ItemStack item, String key) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(new NamespacedKey(Zomfia.getInstance(), key), PersistentDataType.BYTE);
    }

    private static ItemStack item(Material mat, int amount) {
        return new ItemStack(mat, amount);
    }
}