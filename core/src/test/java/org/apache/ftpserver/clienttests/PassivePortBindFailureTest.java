/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.ftpserver.clienttests;

import org.apache.ftpserver.DataConnectionConfiguration;
import org.apache.ftpserver.DataConnectionConfigurationFactory;

/**
 * A PASV whose listener cannot be bound must give its port back to the pool.
 * <p>
 * The port is reserved before the listener is bound. If the bind fails - here because the passive
 * address is not one of this host's - the PASV answers 425, and unless the reservation is undone the
 * port is lost to the pool for good: one more such failure per port and every PASV fails until the
 * server restarts.
 */
public class PassivePortBindFailureTest extends ClientTestTemplate {

    private static final int PORT = 23077;

    @Override
    protected DataConnectionConfigurationFactory createDataConnectionConfigurationFactory() {
        DataConnectionConfigurationFactory factory = new DataConnectionConfigurationFactory();
        factory.setMultiplexPassivePorts(false);
        factory.setPassivePorts(String.valueOf(PORT));
        // TEST-NET-1 (RFC 5737): never assigned to this host, so binding the listener to it fails
        factory.setPassiveAddress("192.0.2.1");
        return factory;
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        assertTrue(client.login(ADMIN_USERNAME, ADMIN_PASSWORD));
    }

    public void testAFailedBindGivesThePortBack() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertEquals("the listener cannot be bound", 425, client.sendCommand("PASV"));
        }
        assertEquals(200, client.sendCommand("NOOP"));

        DataConnectionConfiguration pool = server.getListener("default").getDataConnectionConfiguration();
        int port = pool.requestPassivePort();
        assertEquals("the port of the failed PASVs is free again", PORT, port);
        pool.releasePassivePort(port);
    }
}
