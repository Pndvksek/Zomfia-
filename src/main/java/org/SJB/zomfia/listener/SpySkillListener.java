package org.SJB.zomfia.listener;

import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.RoleManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class SpySkillListener implements CommandExecutor, Listener {

    private final java.util.Map<java.util.UUID, Long> cooldowns = new java.util.HashMap<>();
    private static final long COOLDOWN_MS = 60_000;

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return true;

        if (!GameManager.getInstance().isSpy(player.getUniqueId())) {
            player.sendMessage("§c스파이만 사용할 수 있는 명령어입니다.");
            return true;
        }

        if (GameManager.getInstance().getCurrentState() != GameManager.GameState.DAY) {
            player.sendMessage("§c낮 시간에만 사용 가능합니다!");
            return true;
        }

        long now = System.currentTimeMillis();
        long lastUsed = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now - lastUsed < COOLDOWN_MS) {
            long remaining = (COOLDOWN_MS - (now - lastUsed)) / 1000;
            player.sendMessage("§c쿨타임: §e" + remaining + "초 §c남았습니다.");
            return true;
        }

        if (args.length == 0) {
            player.sendMessage("§4§l[스파이 스킬]");
            player.sendMessage("§c/spy aggro <플레이어> §7— 해당 플레이어에게 좀비 어그로 유도");
            player.sendMessage("§c/spy contaminate §7— 손에 든 음식 1개 오염");
            return true;
        }

        switch (args[0].toLowerCase()) {

            case "aggro" -> {
                if (args.length < 2) {
                    player.sendMessage("§c사용법: /spy aggro <플레이어명>");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null || !GameManager.getInstance().isAlive(target.getUniqueId())) {
                    player.sendMessage("§c해당 플레이어를 찾을 수 없습니다.");
                    return true;
                }
                if (target.equals(player)) {
                    player.sendMessage("§c자기 자신에게는 사용할 수 없습니다.");
                    return true;
                }

                int count = 0;
                for (Entity e : target.getNearbyEntities(25, 10, 25)) {
                    if (e instanceof Zombie zombie) {
                        zombie.setTarget(target);
                        count++;
                    }
                }

                cooldowns.put(player.getUniqueId(), now);

                if (count > 0) {
                    player.sendMessage("§4▶ " + target.getName() + "에게 좀비 " + count + "마리 어그로 유도 성공!");
                } else {
                    player.sendMessage("§c대상 주변에 좀비가 없습니다. 쿨타임은 소모되지 않습니다.");
                    cooldowns.remove(player.getUniqueId());
                }
            }

            // 식량 오염 — 손에 든 음식 1개만
            case "contaminate" -> {
                ItemStack inHand = player.getInventory().getItemInMainHand();

                if (inHand == null || inHand.getType() == Material.AIR) {
                    player.sendMessage("§c오염시킬 음식을 손에 들어주세요.");
                    return true;
                }
                if (!isFood(inHand.getType())) {
                    player.sendMessage("§c음식만 오염시킬 수 있습니다.");
                    return true;
                }
                if (RoleManager.isTrapItem(inHand)) {
                    player.sendMessage("§c이미 오염된 아이템입니다.");
                    return true;
                }

                // 손의 아이템에서 1개만 분리해 오염
                ItemStack contaminated = inHand.clone();
                contaminated.setAmount(1);
                contaminated = RoleManager.makeTrapItem(contaminated, getKoreanName(inHand.getType()));

                // 원래 손 아이템 1개 감소
                inHand.setAmount(inHand.getAmount() - 1);
                // 오염된 1개 인벤토리에 추가
                player.getInventory().addItem(contaminated);

                cooldowns.put(player.getUniqueId(), now);
                player.sendMessage("§4▶ 손에 든 음식 1개를 오염시켰습니다. (몰래 섞어두세요)");
            }

            default -> player.sendMessage("§c알 수 없는 명령어. /spy 로 목록 확인");
        }
        return true;
    }

    // 스파이가 아이템을 손에 들면 오염 여부 알림
    @EventHandler
    public void onHeldItem(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!GameManager.getInstance().isSpy(player.getUniqueId())) return;

        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (RoleManager.isTrapItem(item)) {
            player.sendActionBar(Component.text("☣ 이 아이템은 오염되어 있습니다",
                    NamedTextColor.DARK_RED));
        }
    }

    private boolean isFood(Material mat) {
        return switch (mat) {
            case BREAD, APPLE, COOKED_BEEF, COOKED_CHICKEN,
                 CARROT, POTATO, MILK_BUCKET, SUGAR -> true;
            default -> false;
        };
    }

    private String getKoreanName(Material mat) {
        return switch (mat) {
            case BREAD          -> "식빵";
            case APPLE          -> "사과";
            case COOKED_BEEF    -> "익힌 소고기";
            case COOKED_CHICKEN -> "익힌 닭고기";
            case CARROT         -> "당근";
            case MILK_BUCKET    -> "우유";
            default             -> mat.name();
        };
    }
}