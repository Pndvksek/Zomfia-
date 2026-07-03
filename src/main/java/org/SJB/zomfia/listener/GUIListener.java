package org.SJB.zomfia.listener;

import org.SJB.zomfia.BlindBoxManager;
import org.SJB.zomfia.GameManager;
import org.SJB.zomfia.LootManager;
import org.SJB.zomfia.Zomfia;
import org.SJB.zomfia.gui.*;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Set;
import java.util.UUID;

public class GUIListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();

        // 우리가 만든 커스텀 GUI인지 확인
        boolean isOurGUI =
                title.equals(ZoneSelectGUI.GUI_TITLE)
                        || title.equals(VoteGUI.GUI_TITLE)
                        || title.equals(RevoteGUI.GUI_TITLE)
                        || title.equals(BlindBoxGUI.GUI_TITLE)
                        || title.equals(EscapeSubmitGUI.GUI_TITLE)
                        || title.equals(AssassinateGUI.GUI_TITLE)
                        || title.equals(ProtectGUI.GUI_TITLE);

        // 우리 GUI가 아니면 (일반 상자 등) 그냥 통과 → 아이템 꺼낼 수 있음
        if (!isOurGUI) return;

        // ── 블라인드 제출 GUI (클릭 제출 방식) ──────────────
        // 다른 GUI보다 먼저 처리 (인벤토리 클릭 구분 필요)
        if (title.equals(BlindBoxGUI.GUI_TITLE)) {
            event.setCancelled(true); // 기본적으로 막되, 아래에서 제출 처리

            // 플레이어 본인 인벤토리(아래쪽)를 클릭한 경우 = 제출할 아이템 선택
            if (event.getClickedInventory() == player.getInventory()) {
                ItemStack clicked = event.getCurrentItem();
                if (clicked != null && clicked.getType() != Material.AIR) {
                    boolean success = BlindBoxManager.getInstance()
                            .submit(player.getUniqueId(), clicked);
                    if (success) {
                        // 제출한 아이템 1개 제거
                        clicked.setAmount(clicked.getAmount() - 1);
                        player.sendMessage("§a§l제출 완료! §7결과는 밤에 공개됩니다.");
                        player.closeInventory();
                    } else {
                        player.sendMessage("§c이미 제출했습니다!");
                    }
                }
            }
            return; // 블라인드 GUI 처리 끝
        }

        // 그 외 우리 GUI는 클릭 막기
        if (event.getCurrentItem() == null) return;
        event.setCancelled(true);

        // ── 구역 선택 GUI ──────────────────────────────────
        if (title.equals(ZoneSelectGUI.GUI_TITLE)) {
            String zone = switch (event.getSlot()) {
                case 2 -> "마트";
                case 4 -> "병원";
                case 6 -> "군사기지";
                default -> null;
            };
            if (zone != null) {
                ZoneSelectGUI.recordChoice(player.getUniqueId(), zone);
                player.sendMessage("§a✔ §e" + zone + " §a구역을 선택했습니다! (비공개)");
                player.closeInventory();
            }
        }

        // ── 투표 GUI ──────────────────────────────────────
        if (title.equals(VoteGUI.GUI_TITLE)) {
            if (event.getCurrentItem().getItemMeta() instanceof SkullMeta meta) {
                if (meta.getOwningPlayer() != null) {
                    UUID targetId = meta.getOwningPlayer().getUniqueId();
                    if (GameManager.getInstance().isAlive(targetId)) {
                        VoteGUI.castVote(player.getUniqueId(), targetId);
                        player.closeInventory();
                    }
                }
            }
        }

        // ── 재투표 GUI ────────────────────────────────────
        if (title.equals(RevoteGUI.GUI_TITLE)) {
            if (event.getSlot() == RevoteGUI.EXECUTE_SLOT) {
                RevoteGUI.castVote(player.getUniqueId(), true); // 처형
                player.closeInventory();
            } else if (event.getSlot() == RevoteGUI.PARDON_SLOT) {
                RevoteGUI.castVote(player.getUniqueId(), false); // 사면
                player.closeInventory();
            }
        }

        // ── 탈출 제출 GUI ─────────────────────────────────
        if (title.equals(EscapeSubmitGUI.GUI_TITLE)) {
            if (event.getSlot() == EscapeSubmitGUI.SUBMIT_SLOT) {
                if (GameManager.getInstance().hasAllEssentials(player.getUniqueId())) {
                    player.closeInventory();
                    GameManager.getInstance().handleEscapeWin(player);
                } else {
                    player.sendMessage("§c필수템이 부족합니다. /escape 로 현황 확인");
                }
            }
        }

        // ── 암살 GUI (마피아) ─────────────────────────────
        if (title.equals(AssassinateGUI.GUI_TITLE)) {
            if (event.getCurrentItem().getItemMeta() instanceof SkullMeta meta) {
                if (meta.getOwningPlayer() != null) {
                    UUID targetId = meta.getOwningPlayer().getUniqueId();
                    if (GameManager.getInstance().isAlive(targetId)
                            && !GameManager.getInstance().isSpy(targetId)) {
                        AssassinateGUI.castVote(player.getUniqueId(), targetId);
                        player.closeInventory();
                    }
                }
            }
        }

        // ── 보호 GUI (의사) ───────────────────────────────
        if (title.equals(ProtectGUI.GUI_TITLE)) {
            if (event.getCurrentItem().getItemMeta() instanceof SkullMeta meta) {
                if (meta.getOwningPlayer() != null) {
                    UUID targetId = meta.getOwningPlayer().getUniqueId();
                    if (GameManager.getInstance().isAlive(targetId)) {
                        ProtectGUI.setProtect(player.getUniqueId(), targetId);
                        player.closeInventory();
                    }
                }
            }
        }
    }

    // ── 인벤토리 닫기 감지 → 강제 재오픈 ──────────────────
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        String title = event.getView().getTitle();

        // 아침 — 구역 미선택 시 재오픈
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.MORNING
                && title.equals(ZoneSelectGUI.GUI_TITLE)
                && ZoneSelectGUI.getChoice(player.getUniqueId()).equals("미선택")) {

            Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
                ZoneSelectGUI.open(player);
                player.sendMessage("§c구역을 선택해야 합니다!");
            }, 1L);
        }

        // 투표 페이즈 — 미투표 시 재오픈
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.VOTE
                && title.equals(VoteGUI.GUI_TITLE)
                && !VoteGUI.hasVoted(player.getUniqueId())) {

            Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(), () -> {
                VoteGUI.open(player);
                player.sendMessage("§c투표를 완료해야 합니다!");
            }, 1L);
        }

        // 밤 — 마피아가 암살 GUI 닫으면 재오픈 (아직 대상 미선택 시)
        if (GameManager.getInstance().getCurrentState() == GameManager.GameState.NIGHT
                && title.equals(AssassinateGUI.GUI_TITLE)
                && GameManager.getInstance().isSpy(player.getUniqueId())
                && AssassinateGUI.getTarget() == null) {
            Bukkit.getScheduler().runTaskLater(Zomfia.getInstance(),
                    () -> AssassinateGUI.open(player), 1L);
        }
    }

    // ── 페이즈별 행동 제한 ─────────────────────────────────

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!isRestrictedPhase()) return;
        event.setCancelled(true);
        player.sendMessage("§c지금은 행동할 수 없습니다!");
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!isRestrictedPhase()) return;
        event.setCancelled(true);
        player.sendMessage("§c지금은 행동할 수 없습니다!");
    }

    @EventHandler
    public void onItemDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!isRestrictedPhase()) return;
        event.setCancelled(true);
        player.sendMessage("§c지금은 아이템을 버릴 수 없습니다!");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (!isRestrictedPhase()) return;
        if (event.getClickedBlock() == null) return;
        switch (event.getClickedBlock().getType()) {
            case CHEST, TRAPPED_CHEST, BARREL,
                 CRAFTING_TABLE, FURNACE, ANVIL -> {
                event.setCancelled(true);
                player.sendMessage("§c지금은 상호작용할 수 없습니다!");
            }
            default -> {}
        }
    }

    // ── 필수템 획득 감지 ──────────────────────────────────
    @EventHandler
    public void onItemPickup(PlayerPickupItemEvent event) {
        Player player = event.getPlayer();
        if (!GameManager.getInstance().isAlive(player.getUniqueId())) return;

        ItemStack item = event.getItem().getItemStack();
        String key = LootManager.getEssentialKey(item);

        if (key != null) {
            Set<String> collected = GameManager.getInstance()
                    .getCollectedEssentials(player.getUniqueId());
            if (!collected.contains(key)) {
                GameManager.getInstance().addEssentialItem(player.getUniqueId(), key);
            }
        }
    }

    private boolean isRestrictedPhase() {
        GameManager.GameState state = GameManager.getInstance().getCurrentState();
        return state == GameManager.GameState.MORNING
                || state == GameManager.GameState.EVENING
                || state == GameManager.GameState.VOTE
                || state == GameManager.GameState.LAST_SPEECH
                || state == GameManager.GameState.REVOTE;
    }
}