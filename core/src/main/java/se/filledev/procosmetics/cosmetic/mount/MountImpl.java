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
package se.filledev.procosmetics.cosmetic.mount;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import se.filledev.procosmetics.ProCosmeticsPlugin;
import se.filledev.procosmetics.api.config.Config;
import se.filledev.procosmetics.api.cosmetic.mount.Mount;
import se.filledev.procosmetics.api.cosmetic.mount.MountBehavior;
import se.filledev.procosmetics.api.cosmetic.mount.MountType;
import se.filledev.procosmetics.api.event.CosmeticEntitySpawnEvent;
import se.filledev.procosmetics.api.nms.NMSEntity;
import se.filledev.procosmetics.api.user.User;
import se.filledev.procosmetics.api.util.MetadataUtil;
import se.filledev.procosmetics.cosmetic.CosmeticImpl;

public class MountImpl extends CosmeticImpl<MountType, MountBehavior> implements Mount {

    private final boolean rideOnSpawn;
    private final boolean despawnOnDismount;

    protected NMSEntity nmsEntity;
    protected Entity entity;

    public MountImpl(ProCosmeticsPlugin plugin, User user, MountType type, MountBehavior behavior) {
        super(plugin, user, type, behavior);

        Config config = type.getCategory().getConfig();

        this.rideOnSpawn = config.getBoolean("ride_on_spawn");
        this.despawnOnDismount = config.getBoolean("despawn_on_dismount");
    }

    @Override
    protected void onEquip() {
        user.removeCosmetic(plugin.getCategoryRegistries().morphs(), false, true);
        spawn();

        if (rideOnSpawn && entity.isValid()) {
            entity.addPassenger(player);
        }
        runTaskTimer(plugin, 0L, 1L);
    }

    @Override
    protected void onUpdate() {
        if (nmsEntity != null && entity.isValid()) {
            behavior.onUpdate(this, entity, nmsEntity);

            // Follow player around
            if (entity instanceof LivingEntity && player.getVehicle() != entity && user.isMoving()) {
                nmsEntity.follow(player);
            }
        }
    }

    @Override
    protected void onUnequip() {
        if (nmsEntity != null) {
            nmsEntity = null;
        }

        if (entity != null) {
            entity.remove();
            entity = null;
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Entity clickedEntity = event.getRightClicked();

        if (clickedEntity != entity) {
            return;
        }
        Player clicker = event.getPlayer();

        if (clicker.equals(player)) {
            if (!player.isInsideVehicle()) {
                entity.addPassenger(player);
            }
        } else {
            User clickUser = plugin.getUserManager().getConnected(clicker);

            if (clickUser != null) {
                clickUser.sendMessage(clickUser.translate("cosmetic.mounts.equip.not_owner"));
            }
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getCause() == DamageCause.FALL && event.getEntity() == player
                && player.getVehicle() == entity) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityDismount(EntityDismountEvent event) {
        if (event.getDismounted() == entity && despawnOnDismount) {
            user.removeCosmetic(cosmeticType.getCategory(), false, true);
        }
    }

    // For custom movement so the entity does not move around with its AI while riding it
    @EventHandler(ignoreCancelled = true)
    public void onCustomMount(EntityMountEvent event) {
        if (event.getMount() == entity && event.getMount() instanceof LivingEntity livingEntity) {
            livingEntity.setAI(false);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCustomDismount(EntityDismountEvent event) {
        if (event.getDismounted() == entity && event.getDismounted() instanceof LivingEntity livingEntity) {
            livingEntity.setAI(true);
        }
    }

    @Override
    public void spawn() {
        spawn(player.getLocation());
    }

    @Override
    public void spawn(Location location) {
        // Remove the currently spawned entity and clean up its state before spawning a new one
        if (entity != null) {
            behavior.onUnequip(this);
            onUnequip();
        }
        entity = location.getWorld().spawn(location, cosmeticType.getEntityType().getEntityClass(), entity -> {
            plugin.getPlatformAdapter().setCustomName(entity, user.translate(
                    "cosmetic.mounts.name_tag",
                    Placeholder.unparsed("player", player.getName()),
                    Placeholder.unparsed("cosmetic", cosmeticType.getName(user))));

            if (entity instanceof LivingEntity livingEntity) {
                AttributeInstance maxHealth = livingEntity.getAttribute(Attribute.MAX_HEALTH);

                if (maxHealth != null) {
                    double health = 2.0d; // One full heart
                    maxHealth.setBaseValue(health);
                    livingEntity.setHealth(health);
                }
                AttributeInstance movementSpeed = livingEntity.getAttribute(Attribute.MOVEMENT_SPEED);

                if (movementSpeed != null) {
                    movementSpeed.setBaseValue(cosmeticType.getMovementSpeed());
                }
            }
            nmsEntity = plugin.getNMSManager().entityToNMSEntity(entity);
            MetadataUtil.setCustomEntity(entity);
            behavior.setupEntity(this, entity, nmsEntity);
        });

        // Ensure that the entity has been spawned and was not blocked by other plugins
        if (!entity.isValid()) {
            unequip(false, false);
            return;
        }
        behavior.postSetupEntity(this, entity, nmsEntity);

        CosmeticEntitySpawnEvent event = new CosmeticEntitySpawnEvent(plugin, user, player, entity);
        plugin.getServer().getPluginManager().callEvent(event);
    }

    @Override
    public Entity getEntity() {
        return entity;
    }

    @Override
    public NMSEntity getNMSEntity() {
        return nmsEntity;
    }
}
