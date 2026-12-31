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
package se.filledev.procosmetics.vanish;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import se.filledev.procosmetics.ProCosmeticsPlugin;
import se.filledev.procosmetics.api.user.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class VanishManager {

    private final ProCosmeticsPlugin plugin;
    private final List<VanishHook> hooks = new ArrayList<>();
    private final Set<UUID> hiddenPlayers = new HashSet<>();
    private final Map<UUID, VanishChange> activeChanges = new HashMap<>();

    public VanishManager(ProCosmeticsPlugin plugin) {
        this.plugin = plugin;
    }

    public void registerListeners() {
        plugin.getServer().getPluginManager().registerEvents(new Listeners(), plugin);
    }

    public void registerHook(VanishHook hook) {
        hooks.add(hook);
    }

    public boolean isVanished(Player player) {
        VanishChange change = activeChanges.get(player.getUniqueId());

        for (VanishHook hook : hooks) {
            boolean vanished = change != null && change.hook() == hook ? change.vanished() : hook.isVanished(player);
            if (vanished) {
                return true;
            }
        }
        return false;
    }

    public void updateCosmetics(Player player, VanishHook hook, boolean vanished) {
        if (!player.isOnline()) {
            return;
        }
        UUID uuid = player.getUniqueId();

        // The event can fire before the hook reports the new state. Use the event state
        // for that hook while updating cosmetics, including any equip checks.
        VanishChange previous = activeChanges.put(uuid, new VanishChange(hook, vanished));
        try {
            updateCosmetics(player);
        } finally {
            if (previous == null) {
                activeChanges.remove(uuid);
            } else {
                activeChanges.put(uuid, previous);
            }
        }
    }

    public void updateCosmetics(Player player) {
        User user = plugin.getUserManager().getConnected(player);

        if (user != null) {
            updateCosmetics(user, player);
        }
    }

    private void updateCosmetics(User user, Player player) {
        UUID uuid = player.getUniqueId();

        if (isVanished(player)) {
            if (hiddenPlayers.add(uuid)) {
                user.unequipCosmetics(true, false);
            }
        } else if (hiddenPlayers.remove(uuid) && player.getGameMode() != GameMode.SPECTATOR) {
            user.equipSavedCosmetics(true);
        }
    }

    private final class Listeners implements Listener {

        @EventHandler(priority = EventPriority.MONITOR)
        private void onJoin(PlayerJoinEvent event) {
            updateCosmetics(event.getPlayer());
        }

        @EventHandler(priority = EventPriority.MONITOR)
        private void onQuit(PlayerQuitEvent event) {
            hiddenPlayers.remove(event.getPlayer().getUniqueId());
        }
    }

    private record VanishChange(VanishHook hook, boolean vanished) {
    }
}
