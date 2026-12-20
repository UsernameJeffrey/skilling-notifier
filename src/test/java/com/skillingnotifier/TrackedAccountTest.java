package com.skillingnotifier;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.config.RuneScapeProfileType;
import org.junit.Test;
import static org.junit.Assert.*;

public class TrackedAccountTest
{
    private final RuneScapeProfile first = new RuneScapeProfile("First", RuneScapeProfileType.STANDARD, 1, "a");
    private final RuneScapeProfile second = new RuneScapeProfile("Second", RuneScapeProfileType.STANDARD, 2, "b");
    private final RuneScapeProfile league = new RuneScapeProfile("First", RuneScapeProfileType.DEMONIC_PACTS_LEAGUE, 1, "c");
    private final List<RuneScapeProfile> profiles = Arrays.asList(first, second, league);

    @Test
    public void neverChoosesAnArbitrarySavedAccountOnFirstStart()
    {
        TrackedAccount tracker = new TrackedAccount();
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.observe("a", 123);
        ledger.observe("b", 123);
        assertFalse(tracker.standardProfile(ledger, profiles).isPresent());
        assertFalse(tracker.matches(ledger, "a"));
        assertFalse(tracker.matches(ledger, "b"));
    }

    @Test
    public void activeAccountWinsImmediatelyAndLogoutRetainsIt()
    {
        TrackedAccount tracker = new TrackedAccount();
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        assertTrue(tracker.observe("a"));
        assertEquals(first, tracker.standardProfile(ledger, profiles).get());
        assertTrue(tracker.remember(ledger));
        assertTrue(tracker.observe("b"));
        assertFalse(tracker.matches(ledger, "a"));
        assertTrue(tracker.matches(ledger, "b"));
        assertEquals(second, tracker.standardProfile(ledger, profiles).get());
        assertFalse(tracker.observe(null));
        assertEquals(second, tracker.standardProfile(ledger, profiles).get());
        assertTrue(tracker.remember(ledger));
        DeliveryLedger restarted = new DeliveryLedger(ledger.snapshot());
        assertEquals(second, new TrackedAccount().standardProfile(restarted, profiles).get());
    }

    @Test
    public void currentAccountOverridesSavedLastAccount()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.rememberProfile("a");
        TrackedAccount tracker = new TrackedAccount();
        tracker.observe("b");
        assertEquals(second, tracker.standardProfile(ledger, profiles).get());
        assertFalse(tracker.matches(ledger, "a"));
    }

    @Test
    public void unsupportedOrMissingProfileNeverFallsBackToAnotherAccount()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.rememberProfile("a");
        TrackedAccount tracker = new TrackedAccount();
        tracker.observe("c");
        assertFalse(tracker.standardProfile(ledger, profiles).isPresent());
        assertFalse(tracker.matches(ledger, "a"));
        tracker.remember(ledger);
        assertFalse(new TrackedAccount().standardProfile(new DeliveryLedger(ledger.snapshot()), profiles).isPresent());
        tracker.observe("missing");
        assertFalse(tracker.standardProfile(ledger, profiles).isPresent());
        assertFalse(tracker.matches(ledger, "a"));
    }
}
