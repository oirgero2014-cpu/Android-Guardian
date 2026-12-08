package org.androidguardian.app;
import org.junit.Test;
import static org.junit.Assert.*;

public class MonitorRetryStateTest {
    @Test public void backoffIsBoundedAndResetsOnSuccess() {
        MonitorRetryState r = new MonitorRetryState();
        assertEquals(60000L,r.delayMillis());
        r.failure("tempo limite da consulta excedido");
        assertEquals(1,r.timeouts());
        assertEquals(60000L,r.delayMillis());
        r.failure("Shizuku indisponível");
        assertEquals(120000L,r.delayMillis());
        r.failure("consulta anterior ainda pendente");
        r.failure("consulta anterior ainda pendente");
        assertEquals(180000L,r.delayMillis());
        r.success();
        assertEquals(0,r.streak());
        assertEquals(60000L,r.delayMillis());
        assertEquals(1,r.timeouts());
    }
    @Test public void timeoutDoesNotReleaseAnOutstandingRead() {
        MonitorRetryState r = new MonitorRetryState();
        assertTrue(r.beginRead());
        r.failure("tempo limite da consulta excedido");
        assertTrue(r.readPending());
        assertFalse(r.beginRead());
        r.endRead();
        assertTrue(r.beginRead());
    }
}
