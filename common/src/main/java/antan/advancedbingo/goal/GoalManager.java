package antan.advancedbingo.goal;

import antan.advancedbingo.AdvancedBingo;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Map;
import java.util.TreeMap;

public final class GoalManager extends SimpleJsonResourceReloadListener {
    public static final GoalManager INSTANCE = new GoalManager();

    private Map<ResourceLocation, GoalList> lists = Map.of();

    private GoalManager() {
        super(new Gson(), "bingo_goals");
    }

    public Map<ResourceLocation, GoalList> lists() {
        return lists;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, GoalList> loaded = new TreeMap<>();
        files.forEach((id, json) -> GoalList.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> AdvancedBingo.LOGGER.error("Invalid goal list {}: {}", id, error))
                .ifPresent(list -> loaded.put(id, list)));
        lists = loaded;
        AdvancedBingo.LOGGER.info("Loaded {} goal lists", loaded.size());
    }
}
