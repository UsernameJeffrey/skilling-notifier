package com.skillingnotifier;

import org.junit.Test;
import static org.junit.Assert.*;

public class BirdHouseTimerTest
{
    private static final int[] LOCATIONS = {1, 2, 3, 4};
    private static final String[] FULL_RUN = {"3:1000", "6:1010", "9:1020", "27:1030"};

    @Test
    public void waitsForLastSeededHouse()
    {
        BirdHouseTimer.Run run = BirdHouseTimer.run(FULL_RUN, LOCATIONS, 4000).get();
        assertEquals(4, run.seeded.size());
        assertEquals(4030, run.readyAt);
        assertFalse(run.ready(4029));
        assertTrue(run.ready(4030));
    }

    @Test
    public void unseededAndEmptyHousesDoNotStartTimers()
    {
        BirdHouseTimer.Run run = BirdHouseTimer.run(new String[]{"0:1000", "1:1000", "2:1000", "3:1000"},
            LOCATIONS, 4000).get();
        assertEquals(1, run.seeded.size());
        assertTrue(run.ready(4000));
        assertFalse(BirdHouseTimer.run(new String[]{"0:1000", "1:1000", "2:1000", "4:1000"},
            LOCATIONS, 5000).get().ready(5000));
    }

    @Test
    public void unknownOrCorruptLocationsCannotProduceReadyRun()
    {
        for (String value : new String[]{null, "28:1000", "3:0", "3:5001", "3:abc", "-1:1000", "x"})
        {
            String[] records = FULL_RUN.clone();
            records[2] = value;
            assertFalse(BirdHouseTimer.run(records, LOCATIONS, 5000).isPresent());
        }
    }

    @Test
    public void replantingDelaysASecondRun()
    {
        String[] records = FULL_RUN.clone();
        records[0] = "3:4100";
        BirdHouseTimer.Run run = BirdHouseTimer.run(records, LOCATIONS, 4101).get();
        assertEquals(7100, run.readyAt);
        assertFalse(run.ready(7101 - 2));
        assertTrue(run.ready(7100));
    }
}
