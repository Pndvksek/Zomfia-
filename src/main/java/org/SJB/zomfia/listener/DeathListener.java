package org.SJB.zomfia.listener;

import org.SJB.zomfia.CorpseManager;
import org.SJB.zomfia.GameManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class DeathListener implements Listener {

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        // 게임 중이 아니면 처리 안 함
        if (GameManager.getInstance().getCurrentState()
                == GameManager.GameState.WAITING) return;

        Player player = event.getEntity();

        // 사망 메시지 숨김 (누가 죽였는지 비공개)
        event.setDeathMessage(null);

        // 죽은 자리에 시체 생성
        CorpseManager.getInstance().spawnCorpse(player);

        // 드롭템을 막고 시체만 남기려면 아래 주석 해제
        // event.getDrops().clear();
    }
}