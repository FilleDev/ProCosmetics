/*
 * This file is part of ProCosmetics - https://github.com/FilleDev/ProCosmetics
 * Copyright (C) 2025-2026 FilleDev and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package se.filledev.procosmetics.cosmetic.registry;

import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.jetbrains.annotations.Nullable;
import se.filledev.procosmetics.ProCosmeticsPlugin;
import se.filledev.procosmetics.api.config.Config;
import se.filledev.procosmetics.api.cosmetic.CosmeticRarity;
import se.filledev.procosmetics.api.cosmetic.registry.CosmeticRarityRegistry;
import se.filledev.procosmetics.cosmetic.CosmeticRarityImpl;
import se.filledev.procosmetics.util.EnumUtil;

import java.util.*;

public class CosmeticRarityRegistryImpl implements CosmeticRarityRegistry {

    private final Map<String, CosmeticRarity> rarities = new HashMap<>();
    private final List<CosmeticRarity> sortedRarities = new ArrayList<>();
    private final ProCosmeticsPlugin plugin;
    private CosmeticRarity fallbackRarity;

    public CosmeticRarityRegistryImpl(ProCosmeticsPlugin plugin) {
        this.plugin = plugin;
        load();
    }

    @Override
    public void load() {
        rarities.clear();
        sortedRarities.clear();
        fallbackRarity = null;

        Config config = plugin.getConfigManager().register("rarities");

        for (String key : config.getSectionKeys("rarities")) {
            String path = "rarities." + key + ".";
            boolean enabled = config.getBoolean(path + "enabled");

            if (!enabled) {
                continue;
            }
            int priority = config.getInt(path + "priority");
            TagResolver primaryColor = TagResolver.resolver("rarity_primary_color", Tag.styling(TextColor.fromHexString(config.getString(path + "colors.primary"))));
            TagResolver secondaryColor = TagResolver.resolver("rarity_secondary_color", Tag.styling(TextColor.fromHexString(config.getString(path + "colors.secondary"))));
            int detonations = config.getInt(path + "firework.detonations");
            int tickInterval = config.getInt(path + "firework.tick_interval");

            FireworkEffect fireworkEffect = FireworkEffect.builder()
                    .with(EnumUtil.getType(FireworkEffect.Type.class, config.getString(path + "firework.type")))
                    .withColor(parseColor(config.getString(path + "firework.color")))
                    .withFade(parseColor(config.getString(path + "firework.fade")))
                    .flicker(config.getBoolean(path + "firework.flicker"))
                    .trail(config.getBoolean(path + "firework.trail"))
                    .build();

            CosmeticRarityImpl rarity = new CosmeticRarityImpl(
                    key.toUpperCase(),
                    priority,
                    primaryColor,
                    secondaryColor,
                    detonations,
                    tickInterval,
                    fireworkEffect
            );
            register(rarity);

            if (fallbackRarity == null) {
                fallbackRarity = rarity;
            }
        }

        if (fallbackRarity == null) {
            fallbackRarity = new CosmeticRarityImpl("default", 0, TagResolver.empty(), TagResolver.empty(), 0, 0, null);
        }
    }

    @Override
    public void register(CosmeticRarity rarity) {
        CosmeticRarity previous = rarities.put(rarity.getKey().toLowerCase(), rarity);

        if (previous != null) {
            sortedRarities.remove(previous);

            if (previous == fallbackRarity) {
                fallbackRarity = rarity;
            }
        }
        sortedRarities.add(rarity);
        sortedRarities.sort(Comparator.comparingInt(CosmeticRarity::getPriority));
    }

    @Override
    @Nullable
    public CosmeticRarity get(String key) {
        return rarities.get(key.toLowerCase());
    }

    @Override
    public CosmeticRarity getSafely(String key) {
        return rarities.getOrDefault(key.toLowerCase(), fallbackRarity);
    }

    @Override
    public CosmeticRarity getFallbackRarity() {
        return fallbackRarity;
    }

    @Override
    public List<CosmeticRarity> getRarities() {
        return sortedRarities;
    }

    private static Color parseColor(String colorString) {
        if (colorString == null || colorString.isEmpty()) {
            return Color.BLACK;
        }
        colorString = colorString.trim().toLowerCase();

        try {
            // Hex with prefix: 0xRRGGBB or #RRGGBB
            if (colorString.startsWith("0x")) {
                return Color.fromRGB(Integer.parseInt(colorString.substring(2), 16));
            }
            if (colorString.startsWith("#")) {
                return Color.fromRGB(Integer.parseInt(colorString.substring(1), 16));
            }
            // Decimal (fallback)
            return Color.fromRGB(Integer.parseInt(colorString));
        } catch (Exception e) {
            return Color.BLACK;
        }
    }
}
