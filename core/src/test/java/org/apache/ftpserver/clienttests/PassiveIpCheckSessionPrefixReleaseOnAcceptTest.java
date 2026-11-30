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

import java.util.HashSet;
import java.util.Set;

import org.apache.ftpserver.DataConnectionConfiguration;
import org.apache.ftpserver.DataConnectionConfigurationFactory;
import org.apache.ftpserver.FtpServerFactory;

/**
 * {@link PassiveIpCheckSessionPrefixTest} with each passive port given back as soon as its data
 * connection is accepted: the check, the session's prefix and the guard come first, and every port
 * is free once, and only once, afterwards, whatever they decided.
 */
public class PassiveIpCheckSessionPrefixReleaseOnAcceptTest extends PassiveIpCheckSessionPrefixTest {

    private static final int POOL_SIZE = 4;

    private PassivePortAccounting accounting;

    @Override
    protected DataConnectionConfigurationFactory createDataConnectionConfigurationFactory() {
        DataConnectionConfigurationFactory factory = super.createDataConnectionConfigurationFactory();
        factory.setPassiveReleasePortOnAccept(true);
        return factory;
    }

    @Override
    protected FtpServerFactory createServer() throws Exception {
        FtpServerFactory serverFactory = super.createServer();
        accounting = PassivePortAccounting.install(serverFactory);
        return serverFactory;
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            if (server != null && !server.isStopped()) {
                assertEquals(200, control.sendCommand("NOOP"));
                DataConnectionConfiguration pool = server.getListener("default").getDataConnectionConfiguration();
                Set<Integer> reserved = new HashSet<>();
                int port;
                while ((port = pool.requestPassivePort()) > 0) {
                    assertTrue("port " + port + " handed out twice", reserved.add(port));
                }
                for (int p : reserved) {
                    pool.releasePassivePort(p);
                }
                assertEquals("every port is free after the transfers, accepted or rejected", POOL_SIZE,
                        reserved.size());
                accounting.assertInStep();
            }
        } finally {
            super.tearDown();
        }
    }
}
