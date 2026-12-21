package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import dev.architectury.platform.Platform;
import dev.ftb.mods.ftblibrary.FTBLibrary;
import dev.ftb.mods.ftblibrary.sidebar.SidebarButton;
import dev.ftb.mods.ftblibrary.sidebar.SidebarButtonGroup;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

@Pseudo
@Mixin(targets = {"dev.ftb.mods.ftblibrary.sidebar.SidebarButtonManager"}, remap = false, priority = 1000)
public abstract class SidebarButtonManagerMixin {
    @Shadow @Final private List<SidebarButtonGroup> groups;

    @Overwrite(remap = false)
    public void saveConfig() {
        Path path = Platform.getConfigFolder().resolve("sidebar_buttons.json");
        JsonObject root = new JsonObject();
        String existing = null;
        try {
            if (Files.isRegularFile(path)) {
                existing = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
                String text = existing;
                if (text.startsWith("﻿")) {
                    text = text.substring(1);
                }
                if (!text.isBlank()) {
                    JsonElement parsed = JsonParser.parseString(text);
                    if (!parsed.isJsonObject()) {
                        FTBLibrary.LOGGER.warn("{} is not a JSON object, leaving it unchanged", path);
                        return;
                    }
                    root = parsed.getAsJsonObject();
                }
            }
        } catch (Exception ex) {
            FTBLibrary.LOGGER.warn("Can't parse {}, leaving it unchanged: {}", path, ex.toString());
            return;
        }

        for (SidebarButtonGroup group : this.groups) {
            for (SidebarButton button : group.getButtons()) {
                String namespace = button.getId().m_135827_();
                JsonElement current = root.get(namespace);
                JsonObject values;
                if (current != null && current.isJsonObject()) {
                    values = current.getAsJsonObject();
                } else {
                    values = new JsonObject();
                    root.add(namespace, values);
                }
                values.addProperty(button.getId().m_135815_(), Boolean.valueOf(button.getConfig()));
                root.remove(button.getId().toString());
            }
        }

        Path temp = path.resolveSibling("sidebar_buttons.json.tmp");
        try {
            StringWriter out = new StringWriter();
            JsonWriter writer = new JsonWriter(out);
            writer.setIndent("\t");
            new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create().toJson(root, writer);
            writer.flush();
            String text = out.toString();
            if (text.equals(existing)) {
                return;
            }
            Files.write(temp, text.getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ex) {
            FTBLibrary.LOGGER.error("Failed to save {}", path, ex);
            try {
                Files.deleteIfExists(temp);
            } catch (Exception ignored) {
            }
        }
    }
}
