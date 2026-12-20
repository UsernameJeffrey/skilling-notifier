package com.skillingnotifier;

import com.google.gson.JsonObject;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import net.runelite.api.gameval.ItemID;
import org.junit.Test;
import static com.skillingnotifier.AlertPhase.*;
import static com.skillingnotifier.DeliveryLedger.Channel.*;
import static org.junit.Assert.*;

public class FarmingExpansionTest
{
    private static final long NOW = 120000;
    private final ContractCatalog catalog = new ContractCatalog();
    private final FarmRunTimer timer = new FarmRunTimer(catalog, new ContractTimer(catalog));

    @Test
    public void advanceWindowUsesMinutesAndNeverSendsEarlyAtOrAfterReadiness()
    {
        long ready = NOW + 600;
        assertNull(AlertPhase.due(NOW - 1, ready, true, 10));
        assertEquals(EARLY, AlertPhase.due(NOW, ready, true, 10));
        assertEquals(EARLY, AlertPhase.due(ready - 1, ready, true, 10));
        assertEquals(READY, AlertPhase.due(ready, ready, true, 10));
        assertEquals(READY, AlertPhase.due(ready + 1, ready, true, 10));
        assertNull(AlertPhase.due(NOW, ready, false, 10));
        assertEquals(READY, AlertPhase.due(ready, ready, false, 10));
        assertNull(AlertPhase.due(NOW, NOW + 7201, true, 999));
        assertEquals(EARLY, AlertPhase.due(NOW, NOW + 60, true, 0));
        assertEquals(10, AlertPhase.minutesRemaining(NOW, ready));
        assertEquals(1, AlertPhase.minutesRemaining(ready - 1, ready));
    }

    @Test
    public void allSixteenCategoriesHaveRealMappedGrowingCropsAndDisabledDefaults()
    {
        assertEquals(16, FarmType.values().length);
        assertEquals(78, FarmPatchLocations.PATCHES.size());
        SkillingNotifierConfig config = new SkillingNotifierConfig() {};
        assertFalse(config.notifyBeforeReady());
        assertEquals(10, config.minutesBeforeReady());
        for (FarmType type : FarmType.values())
        {
            assertFalse(type.label, type.enabled(config));
            String key = FarmRunTimer.patches(type).get(0);
            boolean found = false;
            for (int value = 0; value < 256; value++)
            {
                ContractCatalog.State state = catalog.state(type.name(), value);
                if (state != null && "GROWING".equals(state.phase) && state.stage == 0)
                {
                    final String record = value + ":" + NOW;
                    FarmRunTimer.Run run = timer.run(type, patch -> patch.equals(key) ? record : null, NOW, null, null);
                    assertEquals(type.label, 1, run.planted.size());
                    assertTrue(type.label, run.readyAt > NOW);
                    String patchLine = FarmPatchLocations.PATCHES.get(key).name + " (" + state.name + ")";
                    assertEquals(type.label, patchLine, run.notificationPatches());
                    String title = type == FarmType.HERB ? "Herb Run" : type.label;
                    String action = type.healthCheck ? "check health" : "harvest";
                    String sentence = "Player Name your " + type.subject + " are ready to " + action + ".";
                    SkillingNotification message = SkillingNotification.farm("Player Name", run);
                    JsonObject embed = message.discordEmbed(Instant.ofEpochSecond(NOW));
                    assertEquals(type.label, title, embed.get("title").getAsString());
                    assertFalse(type.label, embed.has("author"));
                    assertEquals(type.label, sentence + "\n" + patchLine, embed.get("description").getAsString());
                    assertTrue(type.label, message.telegramHtml().contains(sentence + "\n" + patchLine));
                    SkillingNotification early = message.early(run.readyAt - 60, run.readyAt);
                    String earlyText = sentence.replace("are ready to", "will be ready to")
                        + "\n" + patchLine + "\n\nEstimated ready in 1 minute";
                    assertEquals(type.label, earlyText, early.discordEmbed(Instant.ofEpochSecond(NOW)).get("description").getAsString());
                    assertTrue(type.label, early.telegramHtml().contains(earlyText));
                    assertFalse(run.ready(run.readyAt - 1));
                    assertTrue(run.ready(run.readyAt));
                    assertEquals(type, run.type);
                    found = true;
                    break;
                }
            }
            assertTrue("No healthy growth state for " + type.label, found);
        }
    }

    @Test
    public void seaweedGroupWaitsForLatestPatchAndIgnoresDisease()
    {
        String a = FarmRunTimer.patches(FarmType.SEAWEED).get(0);
        String b = FarmRunTimer.patches(FarmType.SEAWEED).get(1);
        Map<String, String> records = new HashMap<>();
        records.put(a, "4:120000");
        records.put(b, "4:120600");
        FarmRunTimer.Run run = timer.run(FarmType.SEAWEED, records::get, NOW + 600, null, null);
        assertEquals(NOW + 3000, run.readyAt);
        assertEquals(2, run.planted.size());
        assertEquals("Fossil Island (North) (Seaweed)\nFossil Island (South) (Seaweed)", run.notificationPatches());
        assertNull(AlertPhase.due(NOW + 2399, run.readyAt, true, 10));
        assertEquals(EARLY, AlertPhase.due(NOW + 2400, run.readyAt, true, 10));
        records.put(b, "11:120600");
        run = timer.run(FarmType.SEAWEED, records::get, NOW + 600, null, null);
        assertEquals(1, run.planted.size());
        assertEquals(NOW + 2400, run.readyAt);
        records.put(a, "0:120600");
        assertFalse(timer.run(FarmType.SEAWEED, records::get, NOW + 600, null, null).ready(NOW + 600));
    }

    @Test
    public void treeHealthCheckCompletesCycleAndReplantGetsNewReminder()
    {
        String patch = FarmRunTimer.patches(FarmType.TREE).get(0);
        Map<String,String> records = new HashMap<>();
        // Oak is initially growing, then ready to check health, then already checked.
        int growing = -1, mature = -1, checked = -1;
        for (int value = 0; value < 256; value++)
        {
            ContractCatalog.State state = catalog.state("TREE", value);
            if (state == null || state.itemId != ItemID.OAK_LOGS) continue;
            if ("GROWING".equals(state.phase) && state.stage == 0) growing = value;
            if ("GROWING".equals(state.phase) && state.stage == state.stages - 1) mature = value;
            if ("HARVESTABLE".equals(state.phase)) checked = value;
        }
        assertTrue(growing >= 0 && mature >= 0 && checked >= 0);
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        records.put(patch, growing + ":120000");
        FarmRunTimer.Run first = observe(ledger, FarmType.TREE, records, NOW);
        ledger.markFarmsDelivered("a", DISCORD, first, EARLY);
        assertTrue(ledger.farmsDelivered("a", DISCORD, first, EARLY));
        assertFalse(ledger.farmsDelivered("a", DISCORD, first, READY));
        assertFalse(ledger.farmsDelivered("a", TELEGRAM, first, EARLY));
        assertFalse(ledger.farmsDelivered("b", DISCORD, first, EARLY));
        records.put(patch, mature + ":" + first.readyAt);
        ledger = new DeliveryLedger(ledger.snapshot());
        FarmRunTimer.Run grown = observe(ledger, FarmType.TREE, records, first.readyAt);
        assertTrue(grown.ready(first.readyAt));
        assertTrue(ledger.farmsDelivered("a", DISCORD, grown, EARLY));
        assertFalse(ledger.farmsDelivered("a", DISCORD, grown, READY));
        ledger.markFarmsDelivered("a", DISCORD, grown, READY);
        assertTrue(ledger.farmsDelivered("a", DISCORD, grown, READY));
        records.put(patch, checked + ":" + (first.readyAt + 1));
        assertFalse(observe(ledger, FarmType.TREE, records, first.readyAt + 1).ready(first.readyAt + 1));
        records.put(patch, growing + ":" + (first.readyAt + 2));
        FarmRunTimer.Run second = observe(ledger, FarmType.TREE, records, first.readyAt + 2);
        assertFalse(ledger.farmsDelivered("a", DISCORD, second, EARLY));
        assertFalse(ledger.farmsDelivered("a", DISCORD, second, READY));
    }

    @Test
    public void previousHerbReceiptsSurviveUpgradeAndSuppressLateEarlyAlerts()
    {
        String patch = FarmRunTimer.PATCHES.get(0);
        Properties old = new Properties();
        old.setProperty("a.herb.state." + patch, "249:0:120000:120000");
        old.setProperty("a.herb.DISCORD." + patch, "249:120000");
        DeliveryLedger ledger = new DeliveryLedger(old);
        Map<String,String> records = Map.of(patch, "4:120000");
        FarmRunTimer.Run run = observe(ledger, FarmType.HERB, records, NOW);
        assertTrue(ledger.farmsDelivered("a", DISCORD, run, READY));
        assertTrue(ledger.farmsDelivered("a", DISCORD, run, EARLY));
        assertFalse(ledger.farmsDelivered("a", TELEGRAM, run, EARLY));
    }

    @Test
    public void contractAndBirdhouseReceiptsAreIndependentByPhaseAndResetOnNewCycle()
    {
        DeliveryLedger ledger = new DeliveryLedger(new Properties());
        ledger.observe("a", ItemID.LANTADYME);
        ledger.markDelivered("a", DISCORD, EARLY);
        assertTrue(ledger.delivered("a", DISCORD, EARLY));
        assertFalse(ledger.delivered("a", DISCORD, READY));
        ledger.markDelivered("a", DISCORD, READY);
        assertTrue(ledger.delivered("a", DISCORD, EARLY));
        assertFalse(ledger.delivered("b", DISCORD, READY));
        ledger.observe("a", ItemID.RANARR_WEED);
        assertFalse(ledger.delivered("a", DISCORD, EARLY));
        assertFalse(ledger.delivered("a", DISCORD, READY));
        int[] locations = {1, 2, 3, 4};
        BirdHouseTimer.Run houses = BirdHouseTimer.run(new String[]{"3:1000", "6:1010", "9:1020", "27:1030"}, locations, 2000).get();
        ledger.markBirdhousesDelivered("a", DISCORD, houses, EARLY);
        ledger = new DeliveryLedger(ledger.snapshot());
        assertTrue(ledger.birdhousesDelivered("a", DISCORD, houses, EARLY));
        assertFalse(ledger.birdhousesDelivered("a", DISCORD, houses, READY));
        assertFalse(ledger.birdhousesDelivered("a", TELEGRAM, houses, EARLY));
        ledger.markBirdhousesDelivered("a", DISCORD, houses, READY);
        BirdHouseTimer.Run replanted = BirdHouseTimer.run(new String[]{"3:2000", "6:1010", "9:1020", "27:1030"}, locations, 2000).get();
        assertFalse(ledger.birdhousesDelivered("a", DISCORD, replanted, EARLY));
        assertFalse(ledger.birdhousesDelivered("a", DISCORD, replanted, READY));
    }

    @Test
    public void earlyRemindersNeverSayReadyAndUseSameNamesAndLocationsOnBothChannels()
    {
        String patch = FarmRunTimer.patches(FarmType.SEAWEED).get(0);
        FarmRunTimer.Run run = timer.run(FarmType.SEAWEED, k -> k.equals(patch) ? "4:120000" : null, NOW, null, null);
        SkillingNotification early = SkillingNotification.farm("Player Name", run).early(run.readyAt - 600, run.readyAt);
        JsonObject embed = early.discordEmbed(Instant.ofEpochSecond(NOW));
        assertEquals("Seaweed patches (early reminder)", embed.get("title").getAsString());
        String description = embed.get("description").getAsString();
        assertTrue(description.contains("Player Name your seaweed patches will be ready to harvest"));
        assertTrue(description.contains("Fossil Island (North) (Seaweed)"));
        assertTrue(description.contains("Estimated ready in 10 minutes"));
        assertFalse(description.contains("are ready to"));
        assertTrue(early.telegramHtml().contains("Fossil Island (North) (Seaweed)"));
        assertTrue(early.telegramHtml().contains("Estimated ready in 10 minutes"));
        assertEquals("https://static.runelite.net/cache/item/icon/" + ItemID.GIANT_SEAWEED + ".png",
            embed.getAsJsonObject("thumbnail").get("url").getAsString());
        assertTrue(SkillingNotification.contract("Player Name", "Lantadyme", ItemID.LANTADYME, false)
            .early(NOW, NOW + 600).telegramHtml().contains("Farming contract will be ready to harvest"));
        SkillingNotification birds = SkillingNotification.birdhouses().early(NOW, NOW + 60);
        JsonObject birdEmbed = birds.discordEmbed(Instant.ofEpochSecond(NOW));
        assertEquals("Bird houses Run (early reminder)", birdEmbed.get("title").getAsString());
        assertFalse(birdEmbed.has("author"));
        String birdText = "Bird houses will be ready to check\n\nEstimated ready in 1 minute";
        assertEquals(birdText, birdEmbed.get("description").getAsString());
        assertEquals("<b>🟠 Bird houses Run (early reminder)</b>\n\n" + birdText + "\n\nSkilling Notifier", birds.telegramHtml());
    }

    private FarmRunTimer.Run observe(DeliveryLedger ledger, FarmType type, Map<String,String> records, long now)
    {
        FarmRunTimer.Run run = timer.run(type, records::get, now, null, null);
        run.observations.forEach(patch -> ledger.observeFarm("a", patch));
        return run;
    }
}
