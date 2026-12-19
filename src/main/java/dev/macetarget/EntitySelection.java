package dev.macetarget;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.macekill.api.ConfigIo;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Per-entity-type selection, the Meteor-style "Entities" list: every entity type can be toggled on
 * its own instead of being bucketed into hostile/passive/player. Stored next to the game config so
 * it survives restarts and does not depend on the NightX setting kinds.
 */
final class EntitySelection {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<List<String>>() { }.getType();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("macetarget").resolve("entities.json");

    private final Set<ResourceLocation> selected = new LinkedHashSet<>();

    static EntitySelection load() {
        EntitySelection selection = new EntitySelection();
        if (!Files.isRegularFile(FILE)) {
            // First run: every entity type is eligible.
            selection.selectAll();
            return selection;
        }
        boolean parsed = false;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            List<String> ids = GSON.fromJson(reader, TYPE);
            if (ids != null) {
                parsed = true;
                addParsed(ids, selection.selected);
            }
        } catch (IOException | RuntimeException exception) {
            // A broken file must not take the module down; fall back to defaults below.
            System.err.println("[MaceTarget] failed to read " + FILE + ", using all entity types: "
                    + exception);
        }
        if (!parsed) {
            // Missing/invalid JSON is the only case that means "use defaults". A valid empty list
            // is a deliberate "nothing selected" saved by clear() and must stay empty across
            // restarts - refilling it here made clearing the entity picker undo itself.
            selection.selectAll();
        }
        return selection;
    }

    boolean contains(EntityType<?> type) {
        return selected.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    boolean toggle(EntityType<?> type) {
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (!selected.remove(key)) {
            selected.add(key);
        }
        save();
        return selected.contains(key);
    }

    void selectAll() {
        selected.clear();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (key != null) {
                selected.add(key);
            }
        }
        save();
    }

    void clear() {
        selected.clear();
        save();
    }

    int count() {
        return selected.size();
    }

    List<EntityType<?>> sortedTypes() {
        List<EntityType<?>> types = new ArrayList<>(BuiltInRegistries.ENTITY_TYPE.stream().toList());
        types.sort((a, b) -> String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(a))
                .compareTo(String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(b))));
        return types;
    }

    /** Snapshot of the selected entity ids for a named module config export. */
    List<String> exportIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation key : selected) {
            ids.add(key.toString());
        }
        return ids;
    }

    /**
     * Replaces the selection from a config file and persists it. Unparseable ids are skipped, but
     * a deliberate empty list stays empty (the same semantics as load()).
     */
    void importIds(List<String> ids) {
        selected.clear();
        if (ids != null) {
            addParsed(ids, selected);
        }
        save();
    }

    private static void addParsed(Collection<String> rawIds, Set<ResourceLocation> out) {
        for (String id : rawIds) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            if (key != null) {
                out.add(key);
            }
        }
    }

    void save() {
        try {
            ConfigIo.writeString(FILE, GSON.toJson(exportIds()));
        } catch (IOException | RuntimeException ignored) {
            // Persistence is best effort; the in-memory selection still works this session.
        }
    }
}
