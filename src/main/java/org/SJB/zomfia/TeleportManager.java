package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class TeleportManager {

    private static TeleportManager instance;
    private final Map<String, Location> zoneLocations = new HashMap<>();
    private static final Random random = new Random();

    // 등록된 아파트 호실 수 (setapt로 등록한 개수)
    private int apartmentCount = 0;

    // 방 고정 배정 (UUID → 호실 번호 1부터)
    private final Map<UUID, Integer> roomAssignments = new HashMap<>();

    public static TeleportManager getInstance() {
        if (instance == null) instance = new TeleportManager();
        return instance;
    }

    public void setZoneLocation(String zoneName, Location loc) {
        zoneLocations.put(zoneName, loc.clone());
        Bukkit.getConsoleSender().sendMessage("[Zomfia] 구역 등록: " + zoneName +
                " → " + (int)loc.getX() + ", " + (int)loc.getY() + ", " + (int)loc.getZ());
    }

    public Location getZoneLocation(String zoneName) {
        return zoneLocations.get(zoneName);
    }

    // ── 고정 스폰포인트 텔레포트 ─────────────────────────

    public void teleportToZone(Player player, String zoneName) {
        Location loc = zoneLocations.get(zoneName);
        if (loc == null) {
            player.sendMessage("§c[주의] " + zoneName + " 좌표가 설정되지 않았습니다.");
            return;
        }
        player.teleport(loc);
        player.sendMessage("§a✔ §e" + zoneName + " §a(으)로 이동합니다!");
    }

    public void teleportToBase(Player player) {
        teleportToZone(player, "베이스");
    }

    // ── 구역 경계 내 랜덤 스폰 ───────────────────────────

    public void teleportToZoneRandom(Player player, String zoneName) {
        Location[] bounds = LootManager.getInstance().getZoneBoundsForSpawn(zoneName);
        Location fixedSpawn = zoneLocations.get(zoneName);

        if (bounds == null || bounds[0] == null || bounds[1] == null) {
            teleportToZone(player, zoneName);
            return;
        }
        if (fixedSpawn == null) {
            player.sendMessage("§c[주의] " + zoneName + " 좌표가 설정되지 않았습니다.");
            return;
        }

        World world = fixedSpawn.getWorld();
        if (world == null) { teleportToZone(player, zoneName); return; }

        int minX = Math.min((int)bounds[0].getX(), (int)bounds[1].getX());
        int maxX = Math.max((int)bounds[0].getX(), (int)bounds[1].getX());
        int minZ = Math.min((int)bounds[0].getZ(), (int)bounds[1].getZ());
        int maxZ = Math.max((int)bounds[0].getZ(), (int)bounds[1].getZ());
        int baseY = (int) fixedSpawn.getY();

        for (int attempt = 0; attempt < 15; attempt++) {
            int x = minX + random.nextInt(Math.max(1, maxX - minX + 1));
            int z = minZ + random.nextInt(Math.max(1, maxZ - minZ + 1));

            for (int y = baseY + 3; y >= baseY - 2; y--) {
                if (isValidSpawn(world, x, y, z)) {
                    Location spawnLoc = new Location(world, x + 0.5, y, z + 0.5,
                            fixedSpawn.getYaw(), fixedSpawn.getPitch());
                    player.teleport(spawnLoc);
                    player.sendMessage("§a✔ §e" + zoneName + " §a구역으로 이동합니다!");
                    return;
                }
            }
        }

        teleportToZone(player, zoneName);
    }

    private boolean isValidSpawn(World world, int x, int y, int z) {
        Block floor = world.getBlockAt(x, y - 1, z);
        Block feet  = world.getBlockAt(x, y,     z);
        Block head  = world.getBlockAt(x, y + 1, z);

        return floor.getType().isSolid()
                && !feet.getType().isSolid()
                && !head.getType().isSolid()
                && feet.getType()  != Material.WATER
                && feet.getType()  != Material.LAVA
                && head.getType()  != Material.WATER
                && head.getType()  != Material.LAVA;
    }

    public boolean hasLocation(String zoneName) {
        return zoneLocations.containsKey(zoneName);
    }

    // ── 월드 생성/이동 ───────────────────────────────────

    public void createNormalWorld(String worldName, Player player) {
        if (Bukkit.getWorld(worldName) != null) {
            player.sendMessage("§c이미 존재하는 월드입니다: " + worldName);
            return;
        }
        World world = new WorldCreator(worldName).type(WorldType.NORMAL).createWorld();
        if (world != null) {
            player.sendMessage("§a일반 월드 생성 완료: " + worldName);
            player.teleport(world.getSpawnLocation());
        }
    }

    public void createFlatWorld(String worldName, Player player) {
        if (Bukkit.getWorld(worldName) != null) {
            player.sendMessage("§c이미 존재하는 월드입니다: " + worldName);
            return;
        }
        String flatSettings = "{" +
                "\"biome\":\"minecraft:plains\"," +
                "\"layers\":[" +
                "{\"block\":\"minecraft:bedrock\",\"height\":1}," +
                "{\"block\":\"minecraft:dirt\",\"height\":2}," +
                "{\"block\":\"minecraft:grass_block\",\"height\":1}" +
                "]," +
                "\"structures\":{}" +
                "}";
        World world = new WorldCreator(worldName)
                .type(WorldType.FLAT)
                .generatorSettings(flatSettings)
                .generateStructures(false)
                .createWorld();
        if (world != null) {
            player.sendMessage("§a평평한 월드 생성 완료 (마을 없음): " + worldName);
            player.teleport(world.getSpawnLocation());
        }
    }

    public void teleportToWorld(Player player, String worldName) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage("§c월드를 찾을 수 없습니다: " + worldName);
            return;
        }
        player.teleport(world.getSpawnLocation());
        player.sendMessage("§a" + worldName + " 월드로 이동합니다!");
    }

    // ── 아파트 호실 ──────────────────────────────────────

    // 아파트 호실 등록: /zomfia setapt
    public void registerApartment(Location loc) {
        apartmentCount++;
        zoneLocations.put("아파트" + apartmentCount, loc.clone());
        Bukkit.getConsoleSender().sendMessage(
                "[Zomfia] 아파트 " + apartmentCount + "호 등록: "
                        + (int)loc.getX() + ", " + (int)loc.getY() + ", " + (int)loc.getZ());
    }

    public void resetApartments() {
        apartmentCount = 0;
        roomAssignments.clear();
    }

    // ★ 게임 시작 시 방 랜덤 고정 배정
    public void assignApartments(List<UUID> players) {
        roomAssignments.clear();
        if (apartmentCount == 0) return;

        // 1~apartmentCount 호실 번호를 섞어서 배정
        List<Integer> rooms = new ArrayList<>();
        for (int i = 1; i <= apartmentCount; i++) rooms.add(i);
        Collections.shuffle(rooms);

        int idx = 0;
        for (UUID id : players) {
            if (idx >= rooms.size()) break; // 방보다 사람 많으면 남는 사람은 폴백
            roomAssignments.put(id, rooms.get(idx++));
        }
    }

    // ★ 배정된 방 번호 조회 (없으면 -1)
    public int getAssignedRoom(UUID uuid) {
        Integer room = roomAssignments.get(uuid);
        return room == null ? -1 : room;
    }

    // 플레이어를 배정된 호실로 텔레포트
    public void teleportToApartment(Player player) {
        if (apartmentCount == 0) {
            teleportToBase(player);
            return;
        }

        // 배정된 방 우선, 없으면 UUID 기반 고정 폴백
        Integer aptNum = roomAssignments.get(player.getUniqueId());
        if (aptNum == null) {
            aptNum = (Math.abs(player.getUniqueId().hashCode()) % apartmentCount) + 1;
        }

        Location loc = zoneLocations.get("아파트" + aptNum);
        if (loc != null) {
            player.teleport(loc);
            player.sendMessage("§7당신의 방: §e" + aptNum + "호");
        } else {
            teleportToBase(player);
        }
    }
}