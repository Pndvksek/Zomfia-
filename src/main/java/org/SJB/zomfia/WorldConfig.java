package org.SJB.zomfia;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public class WorldConfig {

    // ⚠️ 맵이 있는 월드 이름
    public static final String WORLD_NAME = "zomfia";

    // 탈출 제출 블록 좌표 (이 블록 우클릭 시 제출)
    public static final int SUBMIT_X = 1231;
    public static final int SUBMIT_Y = 65;
    public static final int SUBMIT_Z = 2589;

    // 공용 상자 (블라인드 제출 아이템 + 사망자 소지품이 들어가는 곳)
    public static final int SHARED_CHEST_X = 1255;
    public static final int SHARED_CHEST_Y = 65;
    public static final int SHARED_CHEST_Z1 = 2588;
    public static final int SHARED_CHEST_Z2 = 2589;

    // 게임 시작 시 좌표 자동 등록
    public static void registerAll() {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null) {
            Bukkit.getConsoleSender().sendMessage(
                    "§c[Zomfia] 월드 '" + WORLD_NAME + "'를 찾을 수 없어 좌표 등록 실패!");
            return;
        }

        TeleportManager tp = TeleportManager.getInstance();
        LootManager loot = LootManager.getInstance();

        // ── 베이스 (본 회의장) ──
        Location base = loc(world, 1248, 64, 2589);
        tp.setZoneLocation("베이스", base);
        tp.setZoneLocation("로비", base);
        tp.setZoneLocation("탈출제출", base);

        // ── 구역 스폰포인트 ──
        tp.setZoneLocation("군사기지", loc(world, 1324, 63, 2408));
        tp.setZoneLocation("마트",     loc(world, 1176, 70, 2141));
        tp.setZoneLocation("병원",     loc(world, 895, 71, 2225));

        // ── 구역 경계 (상자 채우기 + 랜덤 스폰 + 좀비 스폰) ──
        loot.setZoneBound1("군사기지", loc(world, 1077, 63, 2532));
        loot.setZoneBound2("군사기지", loc(world, 1571, 92, 2284));

        loot.setZoneBound1("마트", loc(world, 1090, 58, 2193));
        loot.setZoneBound2("마트", loc(world, 1262, 90, 2090));

        loot.setZoneBound1("병원", loc(world, 954, 58, 2309));
        loot.setZoneBound2("병원", loc(world, 836, 109, 2141));

        // ── 숙소 (아파트 호실 1~14) ──
        tp.resetApartments();
        tp.registerApartment(loc(world, 1250, 65, 2637)); // 1번
        tp.registerApartment(loc(world, 1251, 65, 2631)); // 2번
        tp.registerApartment(loc(world, 1251, 65, 2619)); // 3번
        tp.registerApartment(loc(world, 1251, 65, 2613)); // 4번
        tp.registerApartment(loc(world, 1258, 65, 2613)); // 5번
        tp.registerApartment(loc(world, 1258, 65, 2619)); // 6번
        tp.registerApartment(loc(world, 1251, 72, 2637)); // 7번
        tp.registerApartment(loc(world, 1251, 72, 2631)); // 8번
        tp.registerApartment(loc(world, 1251, 72, 2619)); // 9번
        tp.registerApartment(loc(world, 1251, 72, 2613)); // 10번
        tp.registerApartment(loc(world, 1258, 72, 2613)); // 11번
        tp.registerApartment(loc(world, 1258, 72, 2619)); // 12번
        tp.registerApartment(loc(world, 1258, 72, 2631)); // 13번
        tp.registerApartment(loc(world, 1258, 72, 2637)); // 14번

        Bukkit.getConsoleSender().sendMessage(
                "§a[Zomfia] 좌표 자동 등록 완료! (베이스/구역/경계/숙소 14방)");
    }

    private static Location loc(World world, double x, double y, double z) {
        return new Location(world, x + 0.5, y, z + 0.5);
    }
}