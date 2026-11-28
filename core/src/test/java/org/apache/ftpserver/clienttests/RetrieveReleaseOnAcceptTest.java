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

import org.apache.ftpserver.DataConnectionConfigurationFactory;
import org.apache.ftpserver.FtpServerFactory;

/**
 * Runs every {@link RetrieveTest} in passive mode with each passive port given back as soon as its data
 * connection is accepted.
 */
public class RetrieveReleaseOnAcceptTest extends RetrieveTest {

    @Override
    protected DataConnectionConfigurationFactory createDataConnectionConfigurationFactory() {
        DataConnectionConfigurationFactory factory = new DataConnectionConfigurationFactory();
        factory.setMultiplexPassivePorts(false);
        factory.setPassivePorts("23084-23086");
        factory.setPassiveReleasePortOnAccept(true);
        return factory;
    }

    private PassivePortAccounting accounting;

    @Override
    protected FtpServerFactory createServer() throws Exception {
        FtpServerFactory serverFactory = super.createServer();
        accounting = PassivePortAccounting.install(serverFactory);
        return serverFactory;
    }

    /** Once the client has quit, its last transfer's port must have been released exactly once. */
    @Override
    protected void tearDown() throws Exception {
        try {
            try {
                client.quit();
            } catch (Exception e) {
                // already gone
            }
            long deadline = System.currentTimeMillis() + 5000;
            while (!server.getListener("default").getActiveSessions().isEmpty()
                    && System.currentTimeMillis() < deadline) {
                Thread.sleep(20);
            }
            accounting.assertInStep();
        } finally {
            super.tearDown();
        }
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        client.setRemoteVerificationEnabled(false);
        client.enterLocalPassiveMode();
    }
}
