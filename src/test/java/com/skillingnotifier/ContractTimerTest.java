package com.skillingnotifier;

import java.util.Optional;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static org.junit.Assert.*;

public class ContractTimerTest
{
    private static final long NOW = 120000;
    private final ContractCatalog catalog = new ContractCatalog();
    private final ContractTimer timer = new ContractTimer(catalog);

    @Test
    public void allKnownContractsHaveGrowingStates()
    {
        int count = 0;
        for (String patch : new String[] {"TREE", "HERB", "BUSH", "FLOWER", "ALLOTMENT",
            "CACTUS", "FRUIT_TREE", "CELASTRUS", "REDWOOD"})
        {
            java.util.Set<Integer> contracts = new java.util.HashSet<>();
            for (int value = 0; value < 256; value++)
            {
                ContractCatalog.State state = catalog.state(patch, value);
                if (state != null && state.contractType > 0 && "GROWING".equals(state.phase))
                {
                    assertNotNull(catalog.contract(state.itemId));
                    contracts.add(state.contractType);
                }
            }
            count += contracts.size();
        }
        assertEquals(51, count);
    }

    @Test
    public void generatedItemIdsMatchAllRuneLiteContractTypes()
    {
        for (net.runelite.client.plugins.timetracking.farming.Produce produce :
            net.runelite.client.plugins.timetracking.farming.Produce.values())
        {
            if (produce.getContractVarbitValue() > 0)
            {
                ContractCatalog.State generated = catalog.contract(produce.getItemID());
                assertNotNull(produce.getName(), generated);
                assertEquals(produce.getContractVarbitValue(), generated.contractType);
                assertEquals(produce.getName(), generated.name);
                assertEquals(produce.getPatchImplementation().name(), generated.patch);
            }
        }
    }

    @Test
    public void mapleUsesRemainingGrowthStages()
    {
        ContractTimer.Prediction p = timer.predict(ItemID.MAPLE_LOGS, "TREE", "30:120000", NOW, null, null).get();
        assertEquals("Maple", p.crop);
        assertEquals(NOW + 2 * 40 * 60, p.readyAt);
        assertTrue(p.healthCheckRequired);
        assertFalse(p.ready(p.readyAt - 1));
        assertTrue(p.ready(p.readyAt));
        assertFalse(p.observedReady);
    }

    @Test
    public void grownTreeNeedsHealthCheck()
    {
        ContractTimer.Prediction p = timer.predict(ItemID.MAPLE_LOGS, "TREE", "32:120000", NOW, null, null).get();
        assertTrue(p.observedReady);
        assertTrue(p.ready(NOW));
        assertFalse(timer.predict(ItemID.MAPLE_LOGS, "TREE", "33:120000", NOW, null, null).isPresent());
    }

    @Test
    public void ripeHerbCanBeHarvested()
    {
        ContractTimer.Prediction p = timer.predict(ItemID.GUAM_LEAF, "HERB", "8:120000", NOW, null, null).get();
        assertTrue(p.ready(NOW));
        assertFalse(p.healthCheckRequired);
    }

    @Test
    public void diseasedDeadWrongAndEmptyAreNotReady()
    {
        assertFalse(timer.predict(ItemID.MAPLE_LOGS, "TREE", "89:120000", NOW, null, null).isPresent());
        assertFalse(timer.predict(ItemID.MAPLE_LOGS, "TREE", "153:120000", NOW, null, null).isPresent());
        assertFalse(timer.predict(ItemID.OAK_LOGS, "TREE", "32:120000", NOW, null, null).isPresent());
        assertFalse(timer.predict(ItemID.MAPLE_LOGS, "TREE", "0:120000", NOW, null, null).isPresent());
        assertFalse(timer.predict(ItemID.GUAM_LEAF, "TREE", "32:120000", NOW, null, null).isPresent());
    }

    @Test
    public void staleOrMalformedRecordsAreRejected()
    {
        for (String value : new String[] {null, "", "wrong", "30:0", "30:120001", "30:no", "30:1:x", "-1:1"})
        {
            assertFalse(timer.predict(ItemID.MAPLE_LOGS, "TREE", value, NOW, null, null).isPresent());
        }
    }

    @Test
    public void applicableGrowthOffsetMatchesRuneLiteTickBoundary()
    {
        // With a 5-minute offset on a 40-minute cycle, the next boundary is at 122100.
        ContractTimer.Prediction p = timer.predict(ItemID.MAPLE_LOGS, "TREE", "31:120000", NOW, 40, 5).get();
        assertEquals(122100, p.readyAt);
        assertEquals(122400, timer.predict(ItemID.MAPLE_LOGS, "TREE", "31:120000", NOW, 5, 5).get().readyAt);
    }

    @Test
    public void historicalHealthyObservationCanExpireWithoutLogin()
    {
        Optional<ContractTimer.Prediction> p = timer.predict(ItemID.GUAM_LEAF, "HERB", "7:120000", NOW + 1200, null, null);
        assertTrue(p.isPresent());
        assertTrue(p.get().ready(NOW + 1200));
        assertFalse(p.get().observedReady);
    }
}
