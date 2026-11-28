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

package org.apache.ftpserver.impl;

import org.apache.ftpserver.DataConnectionConfiguration;
import org.apache.ftpserver.DataConnectionConfigurationFactory;
import org.apache.ftpserver.ssl.SslConfiguration;

/**
 * <strong>Internal class, do not use directly.</strong>
 *
 * Data connection configuration.
 *
 * @author <a href="http://mina.apache.org">Apache MINA Project</a>
 */
public class DefaultDataConnectionConfiguration implements
        DataConnectionConfiguration {

    // maximum idle time in seconds
    private final int idleTime;
    private final SslConfiguration ssl;

    private final boolean activeEnabled;
    private final String activeLocalAddress;
    private final int activeLocalPort;
    private final boolean activeIpCheck;

    private final String passiveAddress;
    private final String passiveExternalAddress;
    private final PassivePorts passivePorts;
    private final boolean passiveIpCheck;
    private final int passiveIpCheckIpv4PrefixLength;
    private final int passiveIpCheckIpv6PrefixLength;
    private final boolean passiveReuseUnusedListener;
    private final boolean passiveReleasePortOnAccept;

    private final boolean implicitSsl;
    private final boolean multiplexPassivePorts;
    private final int maxTotalPassiveReservations;

    /**
     * Internal constructor, do not use directly. Use
     * {@link DataConnectionConfigurationFactory} instead.
     *
     * @param idleTime The idle time
     * @param ssl he SSL Configuration
     * @param activeEnabled Is active mode enabled?
     * @param activeIpCheck The activa IP check
     * @param activeLocalAddress The active local address
     * @param activeLocalPort The active local port
     * @param passiveAddress The passive address
     * @param passivePorts The passive ports
     * @param passiveExternalAddress The passive external address
     * @param passiveIpCheck The passive IP check
     * @param implicitSsl Implicit SSL
     * @param multiplexPassivePorts Enable passive port multiplexing per client IP
     * @param maxTotalPassiveReservations Global cap for multiplexed passive reservations
     * @param passiveIpCheckIpv4PrefixLength IPv4 bits the passive IP check compares, 0 to 32
     * @param passiveIpCheckIpv6PrefixLength IPv6 bits the passive IP check compares, 0 to 128
     * @param passiveReuseUnusedListener Re-advertise an unused passive listener on PASV/EPSV
     * @param passiveReleasePortOnAccept Release the passive port once its data connection is accepted
     *
     */
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl, boolean multiplexPassivePorts,
        int maxTotalPassiveReservations, int passiveIpCheckIpv4PrefixLength,
        int passiveIpCheckIpv6PrefixLength, boolean passiveReuseUnusedListener,
        boolean passiveReleasePortOnAccept) {
        this.idleTime = idleTime;
        this.ssl = ssl;
        this.activeEnabled = activeEnabled;
        this.activeIpCheck = activeIpCheck;
        this.activeLocalAddress = activeLocalAddress;
        this.activeLocalPort = activeLocalPort;
        this.passiveAddress = passiveAddress;
        this.passivePorts = passivePorts;
        this.passiveExternalAddress = passiveExternalAddress;
        this.passiveIpCheck = passiveIpCheck;
        this.implicitSsl = implicitSsl;
        this.multiplexPassivePorts = multiplexPassivePorts;
        this.maxTotalPassiveReservations = maxTotalPassiveReservations;
        this.passiveIpCheckIpv4PrefixLength = passiveIpCheckIpv4PrefixLength;
        this.passiveIpCheckIpv6PrefixLength = passiveIpCheckIpv6PrefixLength;
        this.passiveReuseUnusedListener = passiveReuseUnusedListener;
        this.passiveReleasePortOnAccept = passiveReleasePortOnAccept;
    }

    /**
     * Constructor that keeps the passive port until the transfer ends.
     *
     * @param idleTime The idle time
     * @param ssl he SSL Configuration
     * @param activeEnabled Is active mode enabled?
     * @param activeIpCheck The activa IP check
     * @param activeLocalAddress The active local address
     * @param activeLocalPort The active local port
     * @param passiveAddress The passive address
     * @param passivePorts The passive ports
     * @param passiveExternalAddress The passive external address
     * @param passiveIpCheck The passive IP check
     * @param implicitSsl Implicit SSL
     * @param multiplexPassivePorts Enable passive port multiplexing per client IP
     * @param maxTotalPassiveReservations Global cap for multiplexed passive reservations
     * @param passiveIpCheckIpv4PrefixLength IPv4 bits the passive IP check compares, 0 to 32
     * @param passiveIpCheckIpv6PrefixLength IPv6 bits the passive IP check compares, 0 to 128
     * @param passiveReuseUnusedListener Re-advertise an unused passive listener on PASV/EPSV
     */
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl, boolean multiplexPassivePorts,
        int maxTotalPassiveReservations, int passiveIpCheckIpv4PrefixLength,
        int passiveIpCheckIpv6PrefixLength, boolean passiveReuseUnusedListener) {
        this(idleTime, ssl, activeEnabled, activeIpCheck, activeLocalAddress, activeLocalPort,
            passiveAddress, passivePorts, passiveExternalAddress, passiveIpCheck,
            implicitSsl, multiplexPassivePorts, maxTotalPassiveReservations,
            passiveIpCheckIpv4PrefixLength, passiveIpCheckIpv6PrefixLength,
            passiveReuseUnusedListener, false);
    }

    /**
     * Constructor without re-advertising unused passive listeners.
     *
     * @param idleTime The idle time
     * @param ssl he SSL Configuration
     * @param activeEnabled Is active mode enabled?
     * @param activeIpCheck The activa IP check
     * @param activeLocalAddress The active local address
     * @param activeLocalPort The active local port
     * @param passiveAddress The passive address
     * @param passivePorts The passive ports
     * @param passiveExternalAddress The passive external address
     * @param passiveIpCheck The passive IP check
     * @param implicitSsl Implicit SSL
     * @param multiplexPassivePorts Enable passive port multiplexing per client IP
     * @param maxTotalPassiveReservations Global cap for multiplexed passive reservations
     * @param passiveIpCheckIpv4PrefixLength IPv4 bits the passive IP check compares, 0 to 32
     * @param passiveIpCheckIpv6PrefixLength IPv6 bits the passive IP check compares, 0 to 128
     */
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl, boolean multiplexPassivePorts,
        int maxTotalPassiveReservations, int passiveIpCheckIpv4PrefixLength,
        int passiveIpCheckIpv6PrefixLength) {
        this(idleTime, ssl, activeEnabled, activeIpCheck, activeLocalAddress, activeLocalPort,
            passiveAddress, passivePorts, passiveExternalAddress, passiveIpCheck,
            implicitSsl, multiplexPassivePorts, maxTotalPassiveReservations,
            passiveIpCheckIpv4PrefixLength, passiveIpCheckIpv6PrefixLength, false);
    }

    /**
     * Constructor that compares whole addresses in the passive IP check.
     *
     * @param idleTime The idle time
     * @param ssl he SSL Configuration
     * @param activeEnabled Is active mode enabled?
     * @param activeIpCheck The activa IP check
     * @param activeLocalAddress The active local address
     * @param activeLocalPort The active local port
     * @param passiveAddress The passive address
     * @param passivePorts The passive ports
     * @param passiveExternalAddress The passive external address
     * @param passiveIpCheck The passive IP check
     * @param implicitSsl Implicit SSL
     * @param multiplexPassivePorts Enable passive port multiplexing per client IP
     * @param maxTotalPassiveReservations Global cap for multiplexed passive reservations
     */
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl, boolean multiplexPassivePorts,
        int maxTotalPassiveReservations) {
        this(idleTime, ssl, activeEnabled, activeIpCheck, activeLocalAddress, activeLocalPort,
            passiveAddress, passivePorts, passiveExternalAddress, passiveIpCheck,
            implicitSsl, multiplexPassivePorts, maxTotalPassiveReservations, 32, 128);
    }

    /**
     * Backward-compatible constructor without global reservation cap.
     *
     * @param idleTime The idle time
     * @param ssl he SSL Configuration
     * @param activeEnabled Is active mode enabled?
     * @param activeIpCheck The activa IP check
     * @param activeLocalAddress The active local address
     * @param activeLocalPort The active local port
     * @param passiveAddress The passive address
     * @param passivePorts The passive ports
     * @param passiveExternalAddress The passive external address
     * @param passiveIpCheck The passive IP check
     * @param implicitSsl Implicit SSL
     * @param multiplexPassivePorts Enable passive port multiplexing per client IP
     * @deprecated use
     * {@link #DefaultDataConnectionConfiguration(int, SslConfiguration, boolean, boolean,
     * String, int, String, PassivePorts, String, boolean, boolean, boolean, int)}
     */
    @Deprecated
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl, boolean multiplexPassivePorts) {
        this(idleTime, ssl, activeEnabled, activeIpCheck, activeLocalAddress, activeLocalPort,
            passiveAddress, passivePorts, passiveExternalAddress, passiveIpCheck,
            implicitSsl, multiplexPassivePorts, 0);
    }

    /**
     * Backward-compatible constructor without multiplex flag.
     *
     * @param idleTime The idle time
     * @param ssl SSL configuration
     * @param activeEnabled active mode enabled flag
     * @param activeIpCheck active IP check flag
     * @param activeLocalAddress active local address
     * @param activeLocalPort active local port
     * @param passiveAddress passive address
     * @param passivePorts passive ports
     * @param passiveExternalAddress passive external address
     * @param passiveIpCheck passive IP check flag
     * @param implicitSsl implicit SSL flag
     * @deprecated use
     * {@link #DefaultDataConnectionConfiguration(int, SslConfiguration, boolean, boolean,
     * String, int, String, PassivePorts, String, boolean, boolean, boolean, int)}
     */
    @Deprecated
    public DefaultDataConnectionConfiguration(int idleTime,
        SslConfiguration ssl, boolean activeEnabled, boolean activeIpCheck,
        String activeLocalAddress, int activeLocalPort, String passiveAddress,
        PassivePorts passivePorts, String passiveExternalAddress,
        boolean passiveIpCheck, boolean implicitSsl) {
        this(idleTime, ssl, activeEnabled, activeIpCheck, activeLocalAddress, activeLocalPort,
            passiveAddress, passivePorts, passiveExternalAddress, passiveIpCheck, implicitSsl, false);
    }

    /**
     * Get the maximum idle time in seconds.
     *
     * {@inheritDoc}
     */
    public int getIdleTime() {
        return idleTime;
    }

    /**
     * Is PORT enabled?
     *
     * {@inheritDoc}
     */
    public boolean isActiveEnabled() {
        return activeEnabled;
    }

    /**
     * Check the PORT IP?
     *
     * {@inheritDoc}
     */
    public boolean isActiveIpCheck() {
        return activeIpCheck;
    }

    /**
     * Get the local address for active mode data transfer.
     *
     * {@inheritDoc}
     */
    public String getActiveLocalAddress() {
        return activeLocalAddress;
    }

    /**
     * Get the active local port number.
     *
     * {@inheritDoc}
     */
    public int getActiveLocalPort() {
        return activeLocalPort;
    }

    /**
     * Get passive host.
     *
     * {@inheritDoc}
     */
    public String getPassiveAddress() {
        return passiveAddress;
    }

    /**
     * Get external passive host.
     *
     * {@inheritDoc}
     */
    public String getPassiveExernalAddress()  {
        return passiveExternalAddress;
    }

    public boolean isPassiveIpCheck() {
        return passiveIpCheck;
    }

    @Override
    public int getPassiveIpCheckIpv4PrefixLength() {
        return passiveIpCheckIpv4PrefixLength;
    }

    @Override
    public int getPassiveIpCheckIpv6PrefixLength() {
        return passiveIpCheckIpv6PrefixLength;
    }

    @Override
    public boolean isPassiveReuseUnusedListener() {
        return passiveReuseUnusedListener;
    }

    @Override
    public boolean isPassiveReleasePortOnAccept() {
        return passiveReleasePortOnAccept;
    }

    /**
     * Get passive data port. Data port number zero (0) means that any available
     * port will be used.
     *
     * {@inheritDoc}
     */
    public synchronized int requestPassivePort() {
        return passivePorts.reserveNextPort();
    }

    /**
     * Get a passive data port from the given allow-list, or -1 when none of them is free.
     *
     * {@inheritDoc}
     */
    @Override
    public synchronized int requestPassivePort(final java.util.List<Integer> allowedPorts) {
        return passivePorts.reserveNextPort(allowedPorts);
    }

    /**
     * Get a passive data port from the given allow-list, waiting up to <code>timeoutMillis</code>
     * for one to be released, or -1 when none becomes free in time.
     * <p>
     * <strong>Deliberately not <code>synchronized</code>.</strong> Waiting happens inside
     * {@link PassivePorts}, which does its own locking, and releasing goes through
     * {@link #releasePassivePort(int)} on <em>this</em> monitor. Holding this monitor while waiting
     * would lock out every release and guarantee that no port could ever come back, turning the
     * wait into a deadlock that only ends at the timeout.
     *
     * {@inheritDoc}
     */
    @Override
    public int requestPassivePort(final java.util.List<Integer> allowedPorts, final long timeoutMillis) {
        return passivePorts.reserveNextPort(allowedPorts, timeoutMillis);
    }

    /**
     * Retrive the passive ports configured for this data connection
     *
     * @return The String of passive ports
     */
    public String getPassivePorts() {
        return passivePorts.toString();
    }

    public java.util.Set<Integer> getPassivePortSet() {
        return passivePorts.getPorts();
    }

    /**
     * Release data port
     *
     * {@inheritDoc}
     */
    public synchronized void releasePassivePort(final int port) {
        passivePorts.releasePort(port);
    }

    /**
     * Get SSL component.
     *
     * {@inheritDoc}
     */
    public SslConfiguration getSslConfiguration() {
        return ssl;
    }

    /**
     * {@inheritDoc}
     */
    public boolean isImplicitSsl() {
        return implicitSsl;
    }

    public boolean isMultiplexPassivePorts() {
        return multiplexPassivePorts;
    }

    public int getMaxTotalPassiveReservations() {
        return maxTotalPassiveReservations;
    }
}
