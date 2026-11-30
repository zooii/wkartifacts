package com.zooi.wkartifacts.artifact;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
public class PlayerTimeData {
    private static final int MAX_SNAPSHOTS = 600;
    private static final Map<UUID, List<Frame>> PLAYER_HISTORY = new HashMap<>();
    private static final Map<UUID, Integer> EXHAUSTION_LEVELS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_USE_TICK = new HashMap<>();
    public record Frame(Vec3 pos, float yRot, float xRot) {}
    public static void recordFrame(Player player) {
        if (player.level().isClientSide) return;
        UUID id = player.getUUID();
        List<Frame> history = PLAYER_HISTORY.computeIfAbsent(id, k -> new ArrayList<>());
        history.add(0, new Frame(player.position(), player.getYRot(), player.getXRot()));
        if (history.size() > MAX_SNAPSHOTS) {
            history.remove(history.size() - 1);
        }
        int exhaustion = EXHAUSTION_LEVELS.getOrDefault(id, 0);
        if (exhaustion > 0 && player.tickCount % 40 == 0) {
            EXHAUSTION_LEVELS.put(id, Math.max(0, exhaustion - 1));
        }
    }
    public static List<Frame> getHistory(Player player) {
        return PLAYER_HISTORY.get(player.getUUID());
    }
    public static int getExhaustion(Player player) {
        return EXHAUSTION_LEVELS.getOrDefault(player.getUUID(), 0);
    }
    public static void addExhaustion(Player player) {
        UUID id = player.getUUID();
        int lastUse = LAST_USE_TICK.getOrDefault(id, 0);
        int currentTick = player.tickCount;
        if (currentTick - lastUse < 40) {
            EXHAUSTION_LEVELS.put(id, getExhaustion(player) + 1);
        }
        LAST_USE_TICK.put(id, currentTick);
    }
}