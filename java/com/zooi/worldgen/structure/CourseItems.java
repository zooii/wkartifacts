package com.zooi.wkartifacts.worldgen.structure;
import com.zooi.wkartifacts.WKArtifacts;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

/**
 * Tracks a "generation" number per dimension. Items the structure managers spawn are stamped with the
 * current generation; when a stamped item from an older generation loads in (e.g. it was sitting in an
 * unloaded chunk when the course was regenerated), it is cancelled before it ever enters the world.
 */
@Mod.EventBusSubscriber(modid = WKArtifacts.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CourseItems {
    private static final String TAG = "WKCourseGen";
    /** Per-dimension saved counter (each ServerLevel has its own data storage). */
    public static class GenerationData extends SavedData {
        public long generation = 0L;
        public static GenerationData get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(GenerationData::load, GenerationData::new, "wkartifacts_course_gen");
        }
        public static GenerationData load(CompoundTag tag) {
            GenerationData data = new GenerationData();
            data.generation = tag.getLong("Generation");
            return data;
        }
        @Override
        public @NotNull CompoundTag save(CompoundTag tag) {
            tag.putLong("Generation", generation);
            return tag;
        }
    }
    /** Call once at the start of generation. Everything stamped with an older number becomes stale. */
    public static long beginGeneration(ServerLevel level) {
        GenerationData data = GenerationData.get(level);
        data.generation++;
        data.setDirty();
        return data.generation;
    }
    /** Call on every item you spawn, before level.addFreshEntity(...). */
    public static void stamp(ItemEntity entity, long generation) {
        entity.getPersistentData().putLong(TAG, generation);
    }
    /** Clears whatever is currently loaded around the origin (the event below handles the unloaded rest). */
    public static void clearLoaded(ServerLevel level, BlockPos origin, double radius) {
        AABB box = new AABB(origin).inflate(radius);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
        level.getEntitiesOfClass(AbstractArrow.class, box).forEach(AbstractArrow::discard);
    }
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof ItemEntity item)) return;
        CompoundTag data = item.getPersistentData();
        if (!data.contains(TAG)) return;
        if (data.getLong(TAG) != GenerationData.get(level).generation) {
            event.setCanceled(true);
        }
    }
}
