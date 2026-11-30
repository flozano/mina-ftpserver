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

package org.apache.ftpserver;

import java.net.InetAddress;
import java.util.List;

import org.apache.ftpserver.ftplet.FtpSession;
import org.apache.ftpserver.ssl.SslConfiguration;

/**
 * Data connection configuration interface.
 *
 * @author <a href="http://mina.apache.org">Apache MINA Project</a>
 */
public interface DataConnectionConfiguration {

    /**
     * Get the maximum idle time in seconds.
     * @return The maximum idle time
     */
    int getIdleTime();

    /**
     * Is active data connection enabled?
     * @return <code>true</code> if active data connections are enabled
     */
    boolean isActiveEnabled();

    /**
     * Check the PORT IP with the client IP?
     * @return <code>true</code> if the PORT IP is verified
     */
    boolean isActiveIpCheck();

    /**
     * Get the active data connection local host.
     * @return The {@link InetAddress} for active connections
     */
    String getActiveLocalAddress();

    /**
     * Get the active data connection local port.
     * @return The active data connection local port
     */
    int getActiveLocalPort();

    /**
     * Get passive server address. null, if not set in the configuration.
     * @return The {@link InetAddress} used for passive connections
     */
    String getPassiveAddress();

    /**
     * Get the passive address that will be returned to clients on the PASV
     * command.
     *
     * @return The passive address to be returned to clients, null if not
     *         configured.
     */
    String getPassiveExernalAddress();

    /**
     * Get the passive ports to be used for data connections. Ports can be
     * defined as single ports, closed or open ranges. Multiple definitions can
     * be separated by commas, for example:
     * <ul>
     * <li>2300 : only use port 2300 as the passive port</li>
     * <li>2300-2399 : use all ports in the range</li>
     * <li>2300- : use all ports larger than 2300</li>
     * <li>2300, 2305, 2400- : use 2300 or 2305 or any port larger than 2400</li>
     * </ul>
     *
     * Defaults to using any available port
     *
     * @return The passive ports string
     */
    String getPassivePorts();

    /**
     * Returns the parsed passive port numbers.
     *
     * @return The set of passive port numbers
     */
    java.util.Set<Integer> getPassivePortSet();

    /**
     * Tells whether or not IP address check is performed when accepting a
     * passive data connection.
     *
     * @return <code>true</code>, if the IP address checking is enabled;
     *         <code>false</code>, otherwise. A value of <code>true</code> means
     *         that site to site transfers are disabled. In other words, a
     *         passive data connection MUST be made from the same IP address
     *         that issued the PASV command.
     */
    boolean isPassiveIpCheck();

    /**
     * How many leading bits of its IPv4 address a passive data connection must share with the
     * control connection when {@link #isPassiveIpCheck()} is enabled. 32, the default, requires
     * the very same address. A shorter prefix, such as 24, also accepts a client whose network
     * sends its data connection out through a neighbouring address, as some NAT pools do.
     *
     * @return The IPv4 prefix length, 0 to 32
     */
    default int getPassiveIpCheckIpv4PrefixLength() {
        return 32;
    }

    /**
     * The IPv6 counterpart of {@link #getPassiveIpCheckIpv4PrefixLength()}. 128, the default,
     * requires the very same address.
     *
     * @return The IPv6 prefix length, 0 to 128
     */
    default int getPassiveIpCheckIpv6PrefixLength() {
        return 128;
    }

    /**
     * The IPv4 prefix length the passive IP check applies to the data connection of this session's
     * passive listener, in place of {@link #getPassiveIpCheckIpv4PrefixLength()}. It is looked up when
     * the listener is opened, by PASV or EPSV, and kept with it: the check a passive port applies is
     * that of the session listening on it.
     * <p>
     * A prefix shorter than {@link #getPassiveIpCheckIpv4PrefixLength()} admits addresses the
     * listener's own prefix would not. Such a connection is still refused when another user is logged
     * in on the listener from exactly its address: a client connecting to a passive port it was given
     * earlier, which another session now listens on, connects from there. A longer prefix only rejects
     * more.
     * <p>
     * Only applies when {@link #isPassiveIpCheck()} is enabled. IPv6 keeps
     * {@link #getPassiveIpCheckIpv6PrefixLength()}.
     *
     * @param session The session opening the passive listener
     * @return The IPv4 prefix length, 0 to 32; by default {@link #getPassiveIpCheckIpv4PrefixLength()}
     */
    default int getPassiveIpCheckIpv4PrefixLength(FtpSession session) {
        return getPassiveIpCheckIpv4PrefixLength();
    }

    /**
     * Whether a PASV/EPSV that arrives while the session still holds an unused passive listener
     * re-advertises that listener instead of closing it and binding a new port.
     * <p>
     * Closing it returns its port to the pool at once, although the client may already have read
     * the first reply and be about to connect there - typically a client that sent PASV twice
     * without waiting. If another session is given that port in the meantime, it accepts this
     * client's data connection and stores the data as its own file. Re-advertising keeps the port
     * with the session that was given it, so whichever reply the client acts on, it connects to its
     * own session. A session only ever has one transfer at a time, so it never needs two listeners.
     * <p>
     * Applies when passive ports are not multiplexed. Defaults to <code>false</code>.
     *
     * @return <code>true</code> to re-advertise an unused passive listener
     */
    default boolean isPassiveReuseUnusedListener() {
        return false;
    }

    /**
     * Whether a passive listener is closed, and its port returned to the pool, as soon as the
     * session's data connection has been accepted from it, rather than when the transfer ends.
     * <p>
     * A passive listener serves exactly one data connection: the next transfer needs a new
     * PASV/EPSV. Kept open for the rest of the transfer, it holds a port of the pool that nobody can
     * use, for as long as the transfer lasts, and with a small pool a few slow transfers are enough
     * to make every other session's PASV wait or fail. The accepted connection does not need the
     * listener, and the port can be bound again while that connection is still open.
     * <p>
     * The port is released only once the connection has passed the passive IP check, when that is
     * enabled; a connection that fails it is closed and the port released as before. After the
     * release, a further connection to the same port is refused while no session holds it, and
     * otherwise reaches the session that does, where the passive IP check applies to it as to any
     * other. With the listener kept open, it would have waited unaccepted until the transfer ended.
     * <p>
     * Applies when passive ports are not multiplexed. Defaults to <code>false</code>.
     *
     * @return <code>true</code> to release the passive port once its data connection is accepted
     */
    default boolean isPassiveReleasePortOnAccept() {
        return false;
    }

    /**
     * Request a passive port. Will block until a port is available
     * @return A free passive part
     */
    int requestPassivePort();

    /**
     * Request a passive port for a specific session, allowing an implementation to take the
     * session into account when choosing one.
     * <p>
     * The default implementation ignores the session and behaves like
     * {@link #requestPassivePort()}.
     *
     * @param session The session the port is requested for
     * @return A free passive port, or -1 if none could be reserved
     */
    default int requestPassivePort(FtpSession session) {
        return requestPassivePort();
    }

    /**
     * Request a passive port restricted to a caller-supplied allow-list.
     * <p>
     * Implementations that honour this must reserve only a port present in
     * <code>allowedPorts</code>, and return -1 when none of them is available rather than falling
     * back to the rest of the pool. Entries are tried in the order given. Callers that intend no
     * restriction use {@link #requestPassivePort()}; this form is not the place to express that.
     * <p>
     * The default implementation ignores the restriction and behaves like
     * {@link #requestPassivePort()}.
     *
     * @param allowedPorts The only ports that may be reserved, most preferred first
     * @return A free passive port, or -1 if none of the allowed ports could be reserved
     */
    default int requestPassivePort(List<Integer> allowedPorts) {
        return requestPassivePort();
    }

    /**
     * Request a passive port restricted to a caller-supplied allow-list, waiting up to
     * <code>timeoutMillis</code> for one to be released if none is free right now.
     * <p>
     * A small pool exhausted by a burst otherwise fails every caller that arrives during it, even
     * though ports are usually held only briefly. Waiting turns that into a short queue. A timeout
     * of 0 or less does not wait and behaves like {@link #requestPassivePort(List)}.
     * <p>
     * The default implementation ignores the timeout and does not wait.
     *
     * @param allowedPorts The only ports that may be reserved, most preferred first
     * @param timeoutMillis How long to wait for a port to be released; 0 or less does not wait
     * @return A free passive port, or -1 if none became available before the deadline
     */
    default int requestPassivePort(List<Integer> allowedPorts, long timeoutMillis) {
        return requestPassivePort(allowedPorts);
    }

    /**
     * Release passive port.
     * @param port The port to be released
     */
    void releasePassivePort(int port);

    /**
     * Get SSL configuration for this data connection.
     * @return The {@link SslConfiguration}
     */
    SslConfiguration getSslConfiguration();

    /**
     * Tells if the connection is implicitely secured
     *
     * @return True if SSL is mandatory for the data channel
     */
    boolean isImplicitSsl();
}
