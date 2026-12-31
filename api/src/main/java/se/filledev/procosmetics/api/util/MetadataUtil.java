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
package se.filledev.procosmetics.api.util;

import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.metadata.FixedMetadataValue;
import org.jetbrains.annotations.Nullable;
import se.filledev.procosmetics.api.ProCosmeticsProvider;

/**
 * Utilities for marking and identifying entities and blocks created by the plugin.
 */
public interface MetadataUtil {

    /**
     * Checks whether the given entity was spawned by the plugin.
     *
     * @param entity the entity to check
     * @return true if the entity was spawned by the plugin, false otherwise or if null
     */
    static boolean isCustomEntity(@Nullable Entity entity) {
        return entity != null && entity.hasMetadata(MetadataType.ENTITY.key());
    }

    /**
     * Marks the given entity as spawned by the plugin.
     *
     * @param entity the entity to mark
     */
    static void setCustomEntity(Entity entity) {
        entity.setMetadata(MetadataType.ENTITY.key(), MetadataType.ENTITY.value());
        setEntityProperties(entity);
    }

    /**
     * Checks whether the given block was placed by the plugin.
     *
     * @param block the block to check
     * @return true if the block was placed by the plugin
     */
    static boolean isCustomBlock(Block block) {
        return block.hasMetadata(MetadataType.BLOCK.key());
    }

    /**
     * Marks the given block as placed by the plugin.
     *
     * @param block the block to mark
     */
    static void setCustomBlock(Block block) {
        block.setMetadata(MetadataType.BLOCK.key(), MetadataType.BLOCK.value());
    }

    /**
     * Removes the plugin's mark from the given block.
     *
     * @param block the block to unmark
     */
    static void removeCustomBlock(Block block) {
        block.removeMetadata(MetadataType.BLOCK.key(), MetadataType.BLOCK.value().getOwningPlugin());
    }

    private static void setEntityProperties(Entity entity) {
        entity.setPersistent(false);
        entity.setInvulnerable(true);
    }

    /**
     * The kinds of metadata the plugin attaches to entities and blocks.
     */
    enum MetadataType {

        /**
         * An entity spawned by the plugin.
         */
        ENTITY("PROCOSMETICS_ENTITY"),

        /**
         * A block placed by the plugin.
         */
        BLOCK("PROCOSMETICS_BLOCK");

        private final String key;
        private FixedMetadataValue value;

        MetadataType(String key) {
            this.key = key;
        }

        /**
         * Gets the metadata key.
         *
         * @return the metadata key
         */
        public String key() {
            return key;
        }

        /**
         * Gets the shared metadata value.
         *
         * @return the metadata value
         */
        public FixedMetadataValue value() {
            if (value == null) {
                value = new FixedMetadataValue(ProCosmeticsProvider.get().getJavaPlugin(), key);
            }
            return value;
        }
    }
}
