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

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import junit.framework.Assert;

import org.apache.ftpserver.DataConnectionConfiguration;
import org.apache.ftpserver.FtpServerFactory;
import org.apache.ftpserver.listener.ListenerFactory;

/**
 * Checks that the server's sessions reserve and release passive ports in step: a port is released
 * only while it is reserved, and reserved only while it is not.
 * <p>
 * The pool itself cannot tell: it forgets which session a port was given to, so a session that
 * releases a port a second time, after the pool has given it to another session, frees it from
 * under that session without any error. The kernel still refuses a second listener on the port,
 * which hides the mistake from a client; what remains is a pool whose free list holds a port that is
 * in use, and a later release of that port that finds it unreserved and wakes nobody waiting for a
 * port. This sees the sequence of calls instead: the second release, or the owner's release after it,
 * is a release of a port that is not reserved.
 * <p>
 * Installed as a dynamic proxy of the listener's {@link DataConnectionConfiguration}, so every method
 * of the interface, present and future, reaches the real configuration unchanged.
 */
public final class PassivePortAccounting {

    private final Set<Integer> reserved = new HashSet<>();

    private final List<String> violations = new ArrayList<>();

    private PassivePortAccounting() {
    }

    /**
     * Wraps the data connection configuration of the server's "default" listener.
     *
     * @param serverFactory The server factory, before the server is created
     * @return The accounting, to check once the test is done
     */
    public static PassivePortAccounting install(final FtpServerFactory serverFactory) {
        PassivePortAccounting accounting = new PassivePortAccounting();
        ListenerFactory listener = new ListenerFactory(serverFactory.getListener("default"));
        DataConnectionConfiguration real = listener.getDataConnectionConfiguration();
        listener.setDataConnectionConfiguration((DataConnectionConfiguration) Proxy.newProxyInstance(
                DataConnectionConfiguration.class.getClassLoader(),
                new Class<?>[] {DataConnectionConfiguration.class},
                (proxy, method, args) -> {
                    if ("releasePassivePort".equals(method.getName())) {
                        accounting.released((Integer) args[0]);
                    }
                    Object result;
                    try {
                        // a waiting request blocks in here: never while holding the accounting lock
                        result = method.invoke(real, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause();
                    }
                    if (method.getName().startsWith("requestPassivePort")) {
                        accounting.reserved((Integer) result);
                    }
                    return result;
                }));
        serverFactory.addListener("default", listener.createListener());
        return accounting;
    }

    private synchronized void reserved(final int port) {
        if (port > 0 && !reserved.add(port)) {
            violations.add("port " + port + " reserved while already reserved");
        }
    }

    private synchronized void released(final int port) {
        if (port > 0 && !reserved.remove(port)) {
            violations.add("port " + port + " released while not reserved");
        }
    }

    /** Fails if any port was released while not reserved, or reserved while reserved. */
    public synchronized void assertInStep() {
        Assert.assertEquals("passive port reservations and releases out of step", new ArrayList<String>(),
                violations);
    }
}
