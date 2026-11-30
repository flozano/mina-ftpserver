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

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.commons.net.ftp.FTPClient;
import org.apache.ftpserver.DataConnectionConfiguration;
import org.apache.ftpserver.DataConnectionConfigurationFactory;
import org.apache.ftpserver.FtpServerFactory;
import org.apache.ftpserver.ftplet.FtpSession;
import org.apache.ftpserver.impl.IODataConnectionFactory;
import org.apache.ftpserver.listener.ListenerFactory;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;

/**
 * The passive IP check with a prefix of the session's own, as an application gives one per user
 * through {@link DataConnectionConfiguration#getPassiveIpCheckIpv4PrefixLength(FtpSession)}. The
 * listener's prefix is /24; admin's sessions get {@link #adminPrefix}, every other user the
 * listener's.
 * <p>
 * admin's control connection comes from 127.0.0.1; the data connection from 127.0.0.1, from a
 * neighbour in the same /24 (127.0.0.2) or from another network (127.1.0.1, another /16). Another
 * site is testuser1, whose control connection may come from that other network.
 * <p>
 * Each test needs those addresses to be bindable. Linux routes all of 127.0.0.0/8 to the loopback
 * interface; other systems may only have 127.0.0.1, and there the tests return without asserting.
 */
public class PassiveIpCheckSessionPrefixTest extends ClientTestTemplate {

    private static final int REJECTED = 551;

    private static final String SAME_ADDRESS = "127.0.0.1";

    private static final String NEIGHBOUR = "127.0.0.2";

    private static final String OTHER_NETWORK = "127.1.0.1";

    private static final Pattern PASV_PORT = Pattern.compile("\\((\\d+),(\\d+),(\\d+),(\\d+),(\\d+),(\\d+)\\)");

    /** The prefix admin's sessions get when a passive listener is opened for them; null: the listener's. */
    protected volatile Integer adminPrefix;

    /** How many times a session's prefix was asked for. */
    protected final AtomicInteger lookups = new AtomicInteger();

    /** admin's control connection. */
    protected FTPClient control;

    /** Other control connections a test opens; closed in tearDown. */
    private final List<FTPClient> others = new ArrayList<>();

    /** What IODataConnectionFactory logged at WARN and above. */
    private final List<String> warnings = new CopyOnWriteArrayList<>();

    private Logger factoryLogger;

    private Level factoryLevel;

    private boolean factoryAdditivity;

    private AppenderSkeleton capture;

    @Override
    protected DataConnectionConfigurationFactory createDataConnectionConfigurationFactory() {
        DataConnectionConfigurationFactory factory = new DataConnectionConfigurationFactory();
        factory.setMultiplexPassivePorts(false);
        factory.setPassivePorts("23050-23053");
        factory.setPassiveIpCheck(!getName().endsWith("WithoutTheCheck"));
        factory.setPassiveIpCheckIpv4PrefixLength(24);
        factory.setPassiveReuseUnusedListener(getName().contains("ReAdvertised"));
        return factory;
    }

    /** Gives admin's sessions {@link #adminPrefix}, and counts the lookups. */
    @Override
    protected FtpServerFactory createServer() throws Exception {
        FtpServerFactory serverFactory = super.createServer();
        ListenerFactory listener = new ListenerFactory(serverFactory.getListener("default"));
        DataConnectionConfiguration real = listener.getDataConnectionConfiguration();
        listener.setDataConnectionConfiguration((DataConnectionConfiguration) Proxy.newProxyInstance(
                DataConnectionConfiguration.class.getClassLoader(),
                new Class<?>[] {DataConnectionConfiguration.class},
                (proxy, method, args) -> {
                    if ("getPassiveIpCheckIpv4PrefixLength".equals(method.getName()) && args != null
                            && args.length == 1) {
                        lookups.incrementAndGet();
                        FtpSession session = (FtpSession) args[0];
                        Integer prefix = adminPrefix;
                        if (prefix != null && session != null && session.getUser() != null
                                && ADMIN_USERNAME.equals(session.getUser().getName())) {
                            return prefix;
                        }
                    }
                    try {
                        return method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                }));
        serverFactory.addListener("default", listener.createListener());
        return serverFactory;
    }

    @Override
    protected boolean isConnectClient() {
        return false;
    }

    @Override
    protected void setUp() throws Exception {
        captureWarnings();
        super.setUp();
        control = createFTPClient();
        control.connect(SAME_ADDRESS, getListenerPort());
        assertTrue(control.login(ADMIN_USERNAME, ADMIN_PASSWORD));
    }

    @Override
    protected void tearDown() throws Exception {
        try {
            for (FTPClient other : others) {
                if (other.isConnected()) {
                    other.disconnect();
                }
            }
            if (control != null && control.isConnected()) {
                control.disconnect();
            }
        } finally {
            try {
                super.tearDown();
            } finally {
                stopCapturingWarnings();
            }
        }
    }

    public void testWithoutASessionPrefixTheListenersApplies() throws Exception {
        if (!bindable(NEIGHBOUR) || !bindable(OTHER_NETWORK)) {
            return;
        }
        assertEquals(226, storeWithDataFrom(NEIGHBOUR));
        assertEquals(REJECTED, storeWithDataFrom(OTHER_NETWORK));
    }

    public void testASessionPrefixShorterThanTheListenersAcceptsAnotherNetwork() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        assertEquals(226, storeWithDataFrom(OTHER_NETWORK));
        assertWarned("SOURCE MISMATCH", "arrived from " + OTHER_NETWORK,
                "control connection is " + SAME_ADDRESS,
                "(passiveIpCheck=true, prefix /0 of this session, listener /24) - connection accepted");
        assertNotWarned("Passive IP Check failed");
    }

    public void testASessionPrefixLongerThanTheListenersRejectsANeighbour() throws Exception {
        if (!bindable(NEIGHBOUR)) {
            return;
        }
        adminPrefix = 32;
        assertEquals(REJECTED, storeWithDataFrom(NEIGHBOUR));
        assertWarned("SOURCE MISMATCH", "arrived from " + NEIGHBOUR,
                "(passiveIpCheck=true, prefix /32 of this session, listener /24) - connection rejected");
        assertWarned("Passive IP Check failed. Closing data connection from /" + NEIGHBOUR
                + " as it does not match the expected address");
    }

    public void testASessionPrefixDoesNotAdmitWhatItDoesNotCover() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 16; // 127.0 and 127.1 differ in the second byte
        assertEquals(REJECTED, storeWithDataFrom(OTHER_NETWORK));
        assertWarned("Passive IP Check failed. Closing data connection from /" + OTHER_NETWORK);
    }

    public void testWhatOnlyTheSessionPrefixAdmitsIsRefusedWhenAnotherUserIsLoggedInFromThere()
            throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        FTPClient other = loginFrom(OTHER_NETWORK, TESTUSER1_USERNAME, TESTUSER_PASSWORD);

        assertEquals(REJECTED, storeWithDataFrom(OTHER_NETWORK));
        assertWarned("SOURCE MISMATCH", "arrived from " + OTHER_NETWORK,
                "- connection rejected, " + TESTUSER1_USERNAME + " is logged in from there");
        assertWarned("Passive IP Check failed. Closing data connection from /" + OTHER_NETWORK
                + ": only this session's prefix /0 admits it, and " + TESTUSER1_USERNAME
                + " is logged in from that address");

        // once that user has gone, the address is the session's own to use again
        other.logout();
        other.disconnect();
        awaitSessions(1);
        assertEquals(226, storeWithDataFrom(OTHER_NETWORK));
    }

    public void testTheSameUserLoggedInFromThereDoesNotRefuseIt() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        loginFrom(OTHER_NETWORK, ADMIN_USERNAME, ADMIN_PASSWORD);
        assertEquals(226, storeWithDataFrom(OTHER_NETWORK));
    }

    public void testASessionNotLoggedInFromThereDoesNotRefuseIt() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        FTPClient other = createFTPClient();
        others.add(other);
        other.connect(InetAddress.getByName(SAME_ADDRESS), getListenerPort(), InetAddress.getByName(OTHER_NETWORK),
                0);
        assertEquals(331, other.user(TESTUSER1_USERNAME));
        assertEquals(226, storeWithDataFrom(OTHER_NETWORK));
    }

    public void testAnotherUserLoggedInFromWithinTheListenersPrefixDoesNotRefuseIt() throws Exception {
        if (!bindable(NEIGHBOUR)) {
            return;
        }
        // the listener's prefix admits it anyway: as before, sites behind one network are not told apart
        adminPrefix = 0;
        loginFrom(NEIGHBOUR, TESTUSER1_USERNAME, TESTUSER_PASSWORD);
        assertEquals(226, storeWithDataFrom(NEIGHBOUR));
    }

    public void testThePrefixIsTheOneTheListenerWasOpenedWith() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        int port = pasv();
        adminPrefix = 32; // too late for the listener already open
        assertEquals(226, storeOn(port, OTHER_NETWORK));
    }

    public void testAReAdvertisedListenerKeepsItsPrefix() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        adminPrefix = 0;
        int port = pasv();
        int asked = lookups.get();
        adminPrefix = 32;
        assertEquals("the unused listener is advertised again", port, pasv());
        assertEquals("and not looked up again", asked, lookups.get());
        assertEquals(226, storeOn(port, OTHER_NETWORK));
    }

    public void testANeighbourAdmittedByTheListenersPrefixIsLogged() throws Exception {
        if (!bindable(NEIGHBOUR)) {
            return;
        }
        assertEquals(226, storeWithDataFrom(NEIGHBOUR));
        assertWarned("SOURCE MISMATCH", "arrived from " + NEIGHBOUR,
                "(passiveIpCheck=true, prefix /24) - connection accepted");
    }

    public void testTheControlConnectionsOwnAddressIsNotLogged() throws Exception {
        adminPrefix = 0;
        assertEquals(226, storeWithDataFrom(SAME_ADDRESS));
        assertNotWarned("SOURCE MISMATCH");
        assertNotWarned("Passive IP Check failed");
    }

    public void testAnotherNetworkIsUsedAndLoggedWithoutTheCheck() throws Exception {
        if (!bindable(OTHER_NETWORK)) {
            return;
        }
        assertEquals(226, storeWithDataFrom(OTHER_NETWORK));
        assertWarned("SOURCE MISMATCH", "arrived from " + OTHER_NETWORK,
                "(passiveIpCheck=false) - connection IS BEING USED");
    }

    /** Logs in from <code>address</code> as <code>user</code>; closed in tearDown. */
    private FTPClient loginFrom(String address, String user, String password) throws Exception {
        FTPClient other = createFTPClient();
        others.add(other);
        other.connect(InetAddress.getByName(SAME_ADDRESS), getListenerPort(), InetAddress.getByName(address), 0);
        assertTrue(other.login(user, password));
        return other;
    }

    /** Waits until the listener has <code>count</code> sessions open. */
    private void awaitSessions(int count) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10000;
        while (server.getListener("default").getActiveSessions().size() != count) {
            assertTrue("sessions still open: " + server.getListener("default").getActiveSessions().size(),
                    System.currentTimeMillis() < deadline);
            Thread.sleep(20);
        }
    }

    private int pasv() throws IOException {
        assertEquals(227, control.sendCommand("PASV"));
        Matcher m = PASV_PORT.matcher(control.getReplyString());
        assertTrue(control.getReplyString(), m.find());
        return Integer.parseInt(m.group(5)) * 256 + Integer.parseInt(m.group(6));
    }

    private int storeWithDataFrom(String dataAddress) throws Exception {
        return storeOn(pasv(), dataAddress);
    }

    /**
     * Opens the data connection to <code>port</code> from <code>dataAddress</code>, then STOR, and
     * returns the reply that ends the transfer.
     */
    private int storeOn(int port, String dataAddress) throws Exception {
        try (Socket data = new Socket()) {
            data.bind(new InetSocketAddress(InetAddress.getByName(dataAddress), 0));
            data.connect(new InetSocketAddress(SAME_ADDRESS, port), 10000);

            assertEquals(150, control.sendCommand("STOR", "from-" + dataAddress + ".txt"));
            try {
                OutputStream out = data.getOutputStream();
                out.write("data".getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (IOException rejected) {
                // the server may already have closed it
            }
        }
        return control.getReply();
    }

    private void assertWarned(String... parts) {
        for (String warning : warnings) {
            boolean all = true;
            for (String part : parts) {
                all &= warning.contains(part);
            }
            if (all) {
                return;
            }
        }
        fail("no warning with all of " + List.of(parts) + " in " + warnings);
    }

    private void assertNotWarned(String part) {
        for (String warning : warnings) {
            assertFalse(warning, warning.contains(part));
        }
    }

    private void captureWarnings() {
        factoryLogger = Logger.getLogger(IODataConnectionFactory.class);
        factoryLevel = factoryLogger.getLevel();
        factoryAdditivity = factoryLogger.getAdditivity();
        capture = new AppenderSkeleton() {
            @Override
            protected void append(LoggingEvent event) {
                if (event.getLevel().isGreaterOrEqual(Level.WARN)) {
                    warnings.add(event.getRenderedMessage());
                }
            }

            @Override
            public void close() {
            }

            @Override
            public boolean requiresLayout() {
                return false;
            }
        };
        factoryLogger.addAppender(capture);
        factoryLogger.setLevel(Level.WARN);
        factoryLogger.setAdditivity(false);
    }

    private void stopCapturingWarnings() {
        if (factoryLogger != null) {
            factoryLogger.removeAppender(capture);
            factoryLogger.setLevel(factoryLevel);
            factoryLogger.setAdditivity(factoryAdditivity);
        }
    }

    private static boolean bindable(String address) {
        try (Socket s = new Socket()) {
            s.bind(new InetSocketAddress(InetAddress.getByName(address), 0));
            return true;
        } catch (IOException e) {
            System.err.println("Skipping: cannot bind " + address + " (" + e.getMessage() + ")");
            return false;
        }
    }
}
