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

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.CassandraContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class CassandraTestResource implements QuarkusTestResourceLifecycleManager {

    static DockerImageName dockerImageName = DockerImageName.parse("cassandra:3.11.10");
    static CassandraContainer<?> cassandraContainer = new CassandraContainer<>(dockerImageName)
            .withExposedPorts(9042);

    @Override
    public Map<String, String> start() {
        cassandraContainer.start();

        // Load CQL script if it exists
        try {
            String scriptPath = "src/test/resources/cql/load.cql";
            if (Files.exists(Paths.get(scriptPath))) {
                String cqlScript = Files.readString(Paths.get(scriptPath)).trim();
                if (!cqlScript.isEmpty()) {
                    // Split by semicolon and execute each statement
                    String[] statements = cqlScript.split(";");
                    for (String statement : statements) {
                        String trimmed = statement.trim();
                        if (!trimmed.isEmpty() && !trimmed.startsWith("--") && !trimmed.startsWith("//")) {
                            cassandraContainer.getSession().execute(trimmed);
                        }
                    }
                }
            }
        } catch (IOException e) {
            // Script loading is optional, continue without it
        }

        HashMap<String, String> map = new HashMap<>();
        map.put("cassandra.host", cassandraContainer.getHost());
        map.put("cassandra.port", String.valueOf(cassandraContainer.getMappedPort(9042)));
        map.put("cassandra.user", cassandraContainer.getUsername());
        map.put("cassandra.pass", cassandraContainer.getPassword());
        return map;
    }

    @Override
    public void stop() {
        if (cassandraContainer != null) {
            cassandraContainer.stop();
        }
    }
}
