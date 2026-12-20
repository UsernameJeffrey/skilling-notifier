package com.skillingnotifier;

import java.util.Properties;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.skillingnotifier.DeliveryLedger.Channel.*;

public class DeliveryLedgerTest
{
    @Test
    public void channelsAndProfilesAreIndependent()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.observe("a", 123);
        ledger.observe("b", 123);
        ledger.markDelivered("a", DISCORD);
        assertTrue(ledger.delivered("a", DISCORD));
        assertFalse(ledger.delivered("a", TELEGRAM));
        assertFalse(ledger.delivered("b", DISCORD));
        assertFalse(ledger.observe("a", 123));
        assertTrue(ledger.delivered("a", DISCORD));
    }

    @Test
    public void receiptSurvivesRestartButNewContractResetsIt()
    {
        DeliveryLedger first = new DeliveryLedger(new Properties());
        first.observe("a", 123);
        first.markDelivered("a", DISCORD);
        DeliveryLedger restarted = new DeliveryLedger(first.snapshot());
        assertTrue(restarted.delivered("a", DISCORD));
        assertTrue(restarted.observe("a", 0));
        assertTrue(restarted.observe("a", 123));
        assertFalse(restarted.delivered("a", DISCORD));
    }

    @Test
    public void changingCropResetsBothChannels()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.observe("a", 123);
        ledger.markDelivered("a", DISCORD);
        ledger.markDelivered("a", TELEGRAM);
        ledger.observe("a", 124);
        assertFalse(ledger.delivered("a", DISCORD));
        assertFalse(ledger.delivered("a", TELEGRAM));
    }

    @Test
    public void birdhouseReceiptsArePerHouseAndCycle()
    {
        int[] locations = {1, 2, 3, 4};
        String[] records = {"3:1000", "6:1010", "9:1020", "27:1030"};
        BirdHouseTimer.Run first = BirdHouseTimer.run(records, locations, 5000).get();
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.markBirdhousesDelivered("a", DISCORD, first);
        ledger = new DeliveryLedger(ledger.snapshot());
        assertTrue(ledger.birdhousesDelivered("a", DISCORD, first));
        assertFalse(ledger.birdhousesDelivered("a", TELEGRAM, first));
        assertFalse(ledger.birdhousesDelivered("b", DISCORD, first));
        records[0] = "0:5000";
        BirdHouseTimer.Run partial = BirdHouseTimer.run(records, locations, 5001).get();
        assertTrue(ledger.birdhousesDelivered("a", DISCORD, partial));
        records[0] = "3:5010";
        BirdHouseTimer.Run second = BirdHouseTimer.run(records, locations, 9000).get();
        assertFalse(ledger.birdhousesDelivered("a", DISCORD, second));
    }

    @Test
    public void selectedAccountPersistsWithoutResettingDeliveryReceipts()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        assertNull(ledger.trackedProfile());
        assertFalse(ledger.rememberProfile(null));
        assertTrue(ledger.rememberProfile("a"));
        ledger.observe("a", 123);
        ledger.markDelivered("a", DISCORD);
        assertTrue(ledger.rememberProfile("b"));
        assertFalse(ledger.delivered("b", DISCORD));
        DeliveryLedger restarted = new DeliveryLedger(ledger.snapshot());
        assertEquals("b", restarted.trackedProfile());
        assertFalse(restarted.rememberProfile("b"));
        assertTrue(restarted.rememberProfile("a"));
        assertTrue(restarted.delivered("a", DISCORD));
    }
}
