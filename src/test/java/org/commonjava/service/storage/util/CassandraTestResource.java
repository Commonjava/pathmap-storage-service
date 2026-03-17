/**
 * Copyright (C) 2021 Red Hat, Inc. (https://github.com/Commonjava/service-parent)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.commonjava.service.storage.util;

import com.datastax.driver.core.Cluster;
import com.datastax.driver.core.Session;
import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.HashMap;
import java.util.Map;

public class CassandraTestResource implements QuarkusTestResourceLifecycleManager {

    static DockerImageName dockerImageName = DockerImageName.parse("cassandra:3.11.10");
    static CassandraContainer<?> cassandraContainer = new CassandraContainer<>(dockerImageName);

    @Override
    public Map<String, String> start() {
        cassandraContainer.start();

        // Wait for Cassandra to be truly ready by attempting to connect
        waitForCassandraToBeReady();

        HashMap<String, String> map = new HashMap<>();
        map.put("cassandra.host", cassandraContainer.getHost());
        map.put("cassandra.port", String.valueOf(cassandraContainer.getMappedPort(9042)));
        map.put("cassandra.user", cassandraContainer.getUsername());
        map.put("cassandra.pass", cassandraContainer.getPassword());
        return map;
    }

    private void waitForCassandraToBeReady() {
        int maxAttempts = 30;
        for (int i = 0; i < maxAttempts; i++) {
            try (Cluster cluster = cassandraContainer.getCluster();
                 Session session = cluster.connect()) {
                // Successfully connected
                return;
            } catch (Exception e) {
                if (i == maxAttempts - 1) {
                    throw new RuntimeException("Cassandra did not become ready in time", e);
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted while waiting for Cassandra", ie);
                }
            }
        }
    }

    @Override
    public void stop() {
        if (cassandraContainer != null) {
            cassandraContainer.stop();
        }
    }
}
