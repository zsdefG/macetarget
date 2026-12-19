package dev.macetarget;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.macekill.api.ConfigJson;
import dev.macekill.api.ConfigModule;
import dev.macekill.api.NightXTab;

import java.util.ArrayList;
import java.util.List;

/**
 * MaceTarget's module config: the Target NightX tab plus the per-entity-type selection kept in
 * {@code config/macetarget/entities.json}.
 */
final class TargetConfigModule implements ConfigModule {

    static final String MODULE_ID = "macetarget";

    private final NightXTab tab;
    private final EntitySelection entities;

    TargetConfigModule(NightXTab tab, EntitySelection entities) {
        this.tab = tab;
        this.entities = entities;
    }

    @Override
    public String id() {
        return MODULE_ID;
    }

    @Override
    public String displayName() {
        return "Target";
    }

    @Override
    public void validateContent(JsonObject content) {
        ConfigJson.validateTabContent(content);
        JsonElement entities = content.get("entities");
        if (entities != null && !entities.isJsonArray()) {
            throw new IllegalArgumentException("entities 必须是字符串数组");
        }
    }

    @Override
    public JsonObject exportContent() {
        JsonObject content = ConfigJson.tabContent(tab);
        JsonArray ids = new JsonArray();
        for (String id : entities.exportIds()) {
            ids.add(id);
        }
        content.add("entities", ids);
        return content;
    }

    @Override
    public int importContent(JsonObject content) {
        JsonElement entitiesElement = content.get("entities");
        if (entitiesElement != null && !entitiesElement.isJsonArray()) {
            throw new IllegalArgumentException("entities 必须是字符串数组");
        }
        int applied = ConfigJson.applyTabContent(tab, content);
        if (entitiesElement != null) {
            List<String> ids = new ArrayList<>();
            for (JsonElement element : entitiesElement.getAsJsonArray()) {
                if (element.isJsonPrimitive()) {
                    ids.add(element.getAsString());
                }
            }
            entities.importIds(ids);
            applied++;
        }
        return applied;
    }
}
