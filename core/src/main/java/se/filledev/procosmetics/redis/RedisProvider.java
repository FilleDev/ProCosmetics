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
package se.filledev.procosmetics.redis;

import redis.clients.jedis.*;
import se.filledev.procosmetics.ProCosmeticsPlugin;

import java.util.UUID;
import java.util.logging.Level;

public class RedisProvider {

    private final RedisClient client;
    private final String serverId;

    public RedisProvider(ProCosmeticsPlugin plugin, String host, int port, String username, String password, boolean ssl) {
        DefaultJedisClientConfig.Builder configBuilder = DefaultJedisClientConfig.builder()
                .timeoutMillis(Protocol.DEFAULT_TIMEOUT);

        // TLS with the JVM's default trust store and settings
        if (ssl) {
            configBuilder.sslOptions(SslOptions.defaults());
        }

        // Only set username if it's not empty
        if (username != null && !username.isEmpty()) {
            configBuilder.user(username);
        }
        // Only set password if it's not empty
        if (password != null && !password.isEmpty()) {
            configBuilder.password(password);
        }
        JedisClientConfig clientConfig = configBuilder.build();

        this.client = RedisClient.builder()
                .hostAndPort(new HostAndPort(host, port))
                .clientConfig(clientConfig)
                .build();
        this.serverId = UUID.randomUUID().toString().substring(0, 8);

        testConnection(plugin);
    }

    public void testConnection(ProCosmeticsPlugin plugin) {
        try {
            String response = client.ping();

            if ("PONG".equals(response)) {
                plugin.getLogger().log(Level.INFO, "[REDIS] Successfully connected to Redis server.");
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "[REDIS] Failed to connect to Redis server.", e);
            e.printStackTrace();
        }
    }

    public void close() {
        if (client != null) {
            client.close();
        }
    }

    public RedisClient getClient() {
        return client;
    }

    public String getServerId() {
        return serverId;
    }
}
