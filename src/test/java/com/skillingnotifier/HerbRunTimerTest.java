package com.skillingnotifier;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.skillingnotifier.DeliveryLedger.Channel.*;

public class HerbRunTimerTest
{
    private static final long NOW = 120000;
    private static final String A = FarmRunTimer.PATCHES.get(0);
    private static final String B = FarmRunTimer.PATCHES.get(1);
    private final ContractCatalog catalog = new ContractCatalog();
    private final FarmRunTimer timer = new FarmRunTimer(catalog, new ContractTimer(catalog));
    private final Map<String, String> records = new HashMap<>();

    private FarmRunTimer.Run run(long now)
    {
        return timer.run(records::get, now, null, null);
    }

    private FarmRunTimer.Run observe(DeliveryLedger ledger, long now)
    {
        FarmRunTimer.Run run = run(now);
        for (FarmRunTimer.Observation patch : run.observations)
        {
            ledger.observeHerb("a", patch);
        }
        return run;
    }

    @Test
    public void waitsForLatestHealthyHerbAndIgnoresUnknownEmptyAndDiseasedPatches()
    {
        assertFalse(run(NOW).ready(NOW));
        records.put(A, "4:120000");
        records.put(B, "33:121200");
        records.put(FarmRunTimer.PATCHES.get(2), "140:120000");
        records.put(FarmRunTimer.PATCHES.get(3), "0:120000");
        long ready = NOW + 80 * 60;
        FarmRunTimer.Run run = run(NOW + 1200);
        assertEquals(2, run.planted.size());
        assertEquals("Ardougne > Guam\nCatherby > Ranarr", run.notificationPatches());
        assertEquals(ready, run.readyAt);
        assertFalse(run.ready(ready - 1));
        assertTrue(run.ready(ready));
        assertEquals(10, FarmRunTimer.PATCHES.size());
    }

    @Test
    public void statusUsesTimeTrackingTickOffsetAndShowsEachPatchInLocalTime()
    {
        records.put(A, "4:120000");
        records.put(B, "36:120000");
        FarmRunTimer.Run run = timer.run(records::get, NOW, 20, 7);
        assertEquals(124380, run.readyAt);
        String status = run.status(NOW, ZoneId.of("Europe/Amsterdam"));
        assertTrue(status.contains("Herb run: Done at 02-01 11:33 (estimated)"));
        assertTrue(status.contains("Ardougne - Guam: Done at 02-01 11:33 (estimated)"));
        assertTrue(status.contains("Catherby - Ranarr: Estimated ready"));
        assertTrue(run.status(run.readyAt, ZoneId.of("Europe/Amsterdam")).contains("Ardougne - Guam: Estimated ready"));
        assertFalse(status.contains("Morytania"));
    }

    @Test
    public void huascaIsTrackedWithoutChangingFarmingContracts()
    {
        records.put(A, "64:120000");
        assertTrue(run(NOW).ready(NOW));
        assertNull(catalog.contract(30097));
    }

    @Test
    public void refreshGrowthAndPartialHarvestNeverRepeatDelivery()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        records.put(A, "4:120000");
        records.put(B, "36:120000");
        FarmRunTimer.Run first = observe(ledger, NOW + 4800);
        assertTrue(first.ready(NOW + 4800));
        ledger.markHerbsDelivered("a", DISCORD, first);
        assertFalse(ledger.herbsDelivered("a", TELEGRAM, first));
        assertFalse(ledger.herbsDelivered("b", DISCORD, first));
        records.put(A, "8:124800");
        records.put(B, "37:124800");
        ledger = new DeliveryLedger(ledger.snapshot());
        assertTrue(ledger.herbsDelivered("a", DISCORD, observe(ledger, NOW + 4800)));
        records.put(A, "9:125100");
        records.put(B, "36:125100");
        assertTrue(ledger.herbsDelivered("a", DISCORD, observe(ledger, NOW + 5100)));
        records.put(B, "0:125101");
        assertTrue(ledger.herbsDelivered("a", DISCORD, observe(ledger, NOW + 5101)));
    }

    @Test
    public void sameHerbReplantCreatesNewCycleEvenWhenOldRunWasOnlyEstimated()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        records.put(A, "8:120000");
        FarmRunTimer.Run first = observe(ledger, NOW);
        ledger.markHerbsDelivered("a", DISCORD, first);
        records.put(A, "4:120100");
        FarmRunTimer.Run second = observe(ledger, NOW + 100);
        assertFalse(second.ready(NOW + 100));
        assertFalse(ledger.herbsDelivered("a", DISCORD, second));
        records.put(A, "8:125000");
        FarmRunTimer.Run ripe = observe(ledger, NOW + 5000);
        assertTrue(ripe.ready(NOW + 5000));
        assertFalse(ledger.herbsDelivered("a", DISCORD, ripe));
        ledger.markHerbsDelivered("a", DISCORD, ripe);
        records.put(A, "0:125001");
        observe(ledger, NOW + 5001);
        records.put(A, "4:125001");
        assertFalse(ledger.herbsDelivered("a", DISCORD, observe(ledger, NOW + 5001)));
    }

    @Test
    public void invalidRecordsDoNotProduceAlerts()
    {
        records.put(A, "4:999999");
        records.put(B, "garbage");
        assertFalse(run(NOW).ready(NOW));
    }
}
