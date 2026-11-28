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
package org.apache.ftpserver.ssl;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.apache.commons.net.ftp.FTPSClient;
import org.apache.ftpserver.DataConnectionConfigurationFactory;
import org.apache.ftpserver.FtpServerFactory;
import org.apache.ftpserver.clienttests.PassivePortAccounting;

/**
 * Explicit TLS (AUTH TLS, PROT P) with each passive port given back as soon as its data connection
 * is accepted: the inherited secure transfer tests, and a second session that gets the one passive
 * port while the first session's TLS transfer is still running on it.
 * <p>
 * The port is given back before the server's side of the TLS handshake, which needs only the
 * accepted connection. Once the first client has completed its handshake, the port is free.
 */
public class PassiveReleaseOnAcceptExplicitTlsTest extends ExplicitSecurityTestTemplate {

    /** The protocol the server's SSL configuration enables. */
    @Override
    protected String getAuthValue() {
        return "TLSv1.2";
    }

    /**
     * The template also sends {@link #getAuthValue()} as the argument of AUTH, which the server only
     * accepts as TLS, TLS-C, TLS-P or SSL; that is why the plain explicit TLS test is ignored. Send
     * AUTH TLS, as clients do.
     */
    @Override
    protected FTPSClient createFTPClient() throws Exception {
        FTPSClient ftps = super.createFTPClient();
        ftps.setAuthValue("TLS");
        return ftps;
    }

    /** Explicit TLS protects the data connection only after PROT P. */
    @Override
    protected boolean expectDataConnectionSecure() {
        return false;
    }

    @Override
    protected DataConnectionConfigurationFactory createDataConnectionConfigurationFactory() {
        DataConnectionConfigurationFactory factory = super.createDataConnectionConfigurationFactory();
        factory.setImplicitSsl(useImplicit());
        factory.setMultiplexPassivePorts(false);
        // one passive port, so that the second session can only get the one the first is using
        factory.setPassivePorts(passivePort());
        factory.setPassiveReuseUnusedListener(true);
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

    /** The one passive port of this test's pool. */
    protected String passivePort() {
        return "23075";
    }

    private FTPSClient secureClient(FTPSClient ftps) throws Exception {
        ftps.setRemoteVerificationEnabled(false);
        ftps.execPBSZ(0);
        ftps.execPROT("P");
        ftps.enterLocalPassiveMode();
        return ftps;
    }

    public void testAnotherSessionGetsThePortDuringATlsTransfer() throws Exception {
        FTPSClient first = secureClient((FTPSClient) client);

        FTPSClient second = (FTPSClient) createFTPClient();
        second.connect("localhost", getListenerPort());
        try {
            assertTrue(second.login(ADMIN_USERNAME, ADMIN_PASSWORD));
            secureClient(second);

            OutputStream firstUpload = first.storeFileStream("first.txt");
            assertNotNull(first.getReplyString(), firstUpload);
            boolean secondStored;
            try {
                // writing completes the first client's TLS handshake, which the server only
                // starts after giving the port back
                firstUpload.write("FIRST-1;".getBytes(StandardCharsets.UTF_8));
                firstUpload.flush();

                secondStored = second.storeFile("second.txt",
                        new ByteArrayInputStream("SECOND".getBytes(StandardCharsets.UTF_8)));

                firstUpload.write("FIRST-2".getBytes(StandardCharsets.UTF_8));
            } finally {
                // ends the first STOR whatever happened, or the session would wait for its data
                // until the idle timeout
                firstUpload.close();
            }
            assertTrue(first.getReplyString(), first.completePendingCommand());
            assertTrue("the second session's upload needs the port of the running transfer: "
                    + second.getReplyString(), secondStored);
        } finally {
            second.disconnect();
        }

        assertEquals("FIRST-1;FIRST-2", read("first.txt"));
        assertEquals("SECOND", read("second.txt"));
    }

    private static String read(String name) throws Exception {
        return new String(Files.readAllBytes(new File(ROOT_DIR, name).toPath()), StandardCharsets.UTF_8);
    }
}
