package com.skillingnotifier;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.timetracking.TimeTrackingConfig;
import net.runelite.client.plugins.timetracking.TimeTrackingPlugin;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(
    name = "Skilling Notifier",
    internalName = "skilling-notifier",
    description = "Discord and Telegram notifications for farming contracts, farming patches and bird houses",
    tags = {"farming", "contract", "herb", "birdhouse", "hunter", "discord", "telegram", "notification"}
)
public class SkillingNotifierPlugin extends Plugin
{
    private static final Logger LOG = LoggerFactory.getLogger(SkillingNotifierPlugin.class);
    private static final String TRACKING = TimeTrackingConfig.CONFIG_GROUP;
    private static final String DELIVERY_FILE = "delivery.properties";
    private static final int FARMING_GUILD = 4922;
    private static final int[] BIRD_LOCATIONS = {VarPlayerID.BIRDHOUSE_TRANSMIT_A, VarPlayerID.BIRDHOUSE_TRANSMIT_B,
        VarPlayerID.BIRDHOUSE_TRANSMIT_C, VarPlayerID.BIRDHOUSE_TRANSMIT_D};

    @Inject private ConfigManager configManager;
    @Inject private SkillingNotifierConfig config;
    @Inject private PluginManager pluginManager;
    @Inject private OkHttpClient httpClient;
    @Inject private Gson gson;

    private volatile Session session;
    private final Object storageLock = new Object();

    @Provides
    SkillingNotifierConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(SkillingNotifierConfig.class);
    }

    @Override
    protected void startUp()
    {
        Session created = new Session();
        session = created;
        created.start();
    }

    @Override
    protected void shutDown()
    {
        Session previous = session;
        session = null;
        if (previous != null)
        {
            previous.stop();
        }
    }

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        Session current = session;
        if (current != null)
        {
            current.onConfigChanged(event);
        }
    }

    @Subscribe
    public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
    {
        Session current = session;
        if (current != null)
        {
            // A null new profile means logout; retain the profile that was just used.
            current.observeAccount(event.getNewProfile() == null ? event.getPreviousProfile() : event.getNewProfile());
        }
    }

    private final class Session
    {
        private volatile ScheduledExecutorService worker;
        private ScheduledFuture<?> timerTask;
        private volatile NotificationSender sender;
        private LocalStore store;
        private ContractCatalog catalog;
        private ContractTimer contractTimer;
        private FarmRunTimer farmTimer;
        private DeliveryLedger ledger;
        private boolean ledgerDirty;
        private final TrackedAccount account = new TrackedAccount();
        private final Map<String, Long> retries = new HashMap<>();

        private boolean active()
        {
            return session == this && worker != null;
        }

        void start()
        {
            ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread thread = new Thread(r, "skilling-notifier");
                thread.setDaemon(true);
                return thread;
            });
            worker = executor;
            account.observe(configManager.getRSProfileKey());
            sender = new NotificationSender(httpClient, gson);
            executor.execute(() -> {
                try
                {
                    synchronized (storageLock)
                    {
                        if (!active())
                        {
                            return;
                        }
                        store = new LocalStore(getPluginDirectory());
                        catalog = new ContractCatalog();
                        contractTimer = new ContractTimer(catalog);
                        farmTimer = new FarmRunTimer(catalog, contractTimer);
                        ledger = new DeliveryLedger(store.load(DELIVERY_FILE));
                    }
                    ledgerDirty = false;
                    rememberAccount();
                    flushLedger();
                    retries.clear();
                    LOG.debug("Skilling Notifier loaded");
                }
                catch (IOException | RuntimeException e)
                {
                    ledger = null;
                    LOG.warn("Skilling Notifier could not load its private data. Notifications are paused.");
                }
            });
            timerTask = executor.scheduleWithFixedDelay(this::checkSafely, 5, 10, TimeUnit.SECONDS);
        }

        void stop()
        {
            ScheduledExecutorService executor = worker;
            worker = null;
            if (timerTask != null)
            {
                timerTask.cancel(true);
                timerTask = null;
            }
            NotificationSender current = sender;
            if (current != null)
            {
                current.close();
            }
            if (executor != null)
            {
                executor.shutdownNow();
            }
        }

        private void submit(Runnable task)
        {
            ScheduledExecutorService executor = worker;
            if (executor != null && active())
            {
                try
                {
                    executor.execute(task);
                }
                catch (RejectedExecutionException ignored)
                {
                    // Plugin was disabled while an event was queued.
                }
            }
        }

        void observeAccount(String key)
        {
            if (account.observe(key))
            {
                // The volatile selection changes immediately, even while the worker is busy.
                NotificationSender current = sender;
                if (current != null)
                {
                    current.cancelObsoleteRequest();
                }
                submit(() -> {
                    if (ledger != null)
                    {
                        rememberAccount();
                        flushLedger();
                    }
                });
            }
        }

        private void rememberAccount()
        {
            if (account.remember(ledger))
            {
                ledgerDirty = true;
            }
        }

        private Optional<RuneScapeProfile> trackedProfile()
        {
            return account.standardProfile(ledger, configManager.getRSProfiles());
        }

        void onConfigChanged(ConfigChanged event)
        {
            if (TRACKING.equals(event.getGroup()) && "contract".equals(event.getKey()) && event.getProfile() != null)
            {
                String profileKey = event.getProfile();
                int newItem = number(event.getNewValue());
                submit(() -> {
                    if (ledger != null && account.matches(ledger, profileKey)
                        && trackedProfile().isPresent() && ledger.observe(profileKey, newItem))
                    {
                        ledgerDirty = true;
                        flushLedger();
                    }
                });
                return;
            }
            if (TRACKING.equals(event.getGroup()) && FarmPatchLocations.PATCHES.containsKey(event.getKey()) && event.getProfile() != null)
            {
                String profileKey = event.getProfile();
                String patch = event.getKey();
                String observation = event.getNewValue();
                submit(() -> {
                    if (ledger != null && account.matches(ledger, profileKey) && trackedProfile().isPresent())
                    {
                        farmTimer.parse(patch, observation, Instant.now().getEpochSecond(), null, null).ifPresent(value -> {
                            if (ledger.observeFarm(profileKey, value))
                            {
                                ledgerDirty = true;
                                flushLedger();
                            }
                        });
                    }
                });
                return;
            }
            if (!SkillingNotifierConfig.GROUP.equals(event.getGroup()))
            {
                return;
            }
            String key = event.getKey();
            if (("sendDiscordTest".equals(key) || "sendTelegramTest".equals(key) || "showStatus".equals(key))
                && Boolean.parseBoolean(event.getNewValue()))
            {
                configManager.setConfiguration(SkillingNotifierConfig.GROUP, key, false);
                submit(() -> {
                    if ("sendDiscordTest".equals(key))
                    {
                        sendTest(DeliveryLedger.Channel.DISCORD);
                    }
                    else if ("sendTelegramTest".equals(key))
                    {
                        sendTest(DeliveryLedger.Channel.TELEGRAM);
                    }
                    else if (ledger == null)
                    {
                        dialog("Skilling Notifier could not load its local data. Check the RuneLite log.");
                    }
                    else
                    {
                        showStatus();
                    }
                });
            }
            else if ("discordNotifications".equals(key) || "telegramNotifications".equals(key)
                || "discordWebhook".equals(key) || "discordUserId".equals(key)
                || "telegramBotToken".equals(key) || "telegramChatId".equals(key))
            {
                submit(retries::clear);
            }
        }

        private boolean trackingEnabled()
        {
            return pluginManager.getPlugins().stream().filter(p -> p instanceof TimeTrackingPlugin)
                .anyMatch(pluginManager::isPluginEnabled);
        }

        private void checkSafely()
        {
            if (ledger == null || !active())
            {
                return;
            }
            try
            {
                rememberAccount();
                if (!flushLedger() || !trackingEnabled())
                {
                    return;
                }
                Optional<RuneScapeProfile> selected = trackedProfile();
                if (!selected.isPresent() || !active() || Thread.currentThread().isInterrupted())
                {
                    return;
                }
                String key = selected.get().getKey();
                if (!account.matches(ledger, key))
                {
                    return;
                }
                long now = Instant.now().getEpochSecond();
                int item = number(read(key, "contract"));
                if (ledger.observe(key, item))
                {
                    ledgerDirty = true;
                    if (!flushLedger())
                    {
                        return;
                    }
                }
                // Observe every supported type before delivering, even when its alerts are disabled.
                // That preserves planting identities if a user later enables a type.
                for (FarmType type : FarmType.values())
                {
                    observeFarms(key, predictFarms(type, key, now));
                }
                if (!flushLedger())
                {
                    return;
                }
                String player = selected.get().getDisplayName();
                if (player == null || player.trim().isEmpty())
                {
                    return;
                }
                if (config.notifyWhenReady() && item > 0)
                {
                    sendContract(key, player, item);
                }
                for (FarmType type : FarmType.values())
                {
                    if (!account.matches(ledger, key))
                    {
                        return;
                    }
                    if (type.enabled(config))
                    {
                        sendFarms(type, key, player);
                    }
                }
                if (config.notifyBirdhouses() && account.matches(ledger, key))
                {
                    Optional<BirdHouseTimer.Run> run = predictBirdhouses(key, Instant.now().getEpochSecond());
                    if (run.isPresent() && !run.get().seeded.isEmpty())
                    {
                        sendBirdhouses(key, player, run.get());
                    }
                }
            }
            catch (RuntimeException e)
            {
                // Exclude exception text because configuration or request URLs may hold secrets.
                LOG.debug("Skilling Notifier timer check failed: {}", e.getClass().getSimpleName());
            }
        }

        private String read(String profile, String key)
        {
            return configManager.getConfiguration(TRACKING, profile, key);
        }

        private int number(String value)
        {
            Integer parsed = optionalNumber(value);
            return parsed == null ? 0 : parsed;
        }

        private Integer optionalNumber(String value)
        {
            try
            {
                return value == null ? null : Integer.valueOf(value);
            }
            catch (NumberFormatException e)
            {
                return null;
            }
        }

        private Optional<ContractTimer.Prediction> predictContract(String profile, int item, long now)
        {
            ContractCatalog.State contract = catalog.contract(item);
            if (contract == null)
            {
                return Optional.empty();
            }
            int[] patches;
            switch (contract.patch)
            {
                case "TREE": patches = new int[] {VarbitID.FARMING_TRANSMIT_G}; break;
                case "HERB": patches = new int[] {VarbitID.FARMING_TRANSMIT_E}; break;
                case "BUSH": patches = new int[] {VarbitID.FARMING_TRANSMIT_B}; break;
                case "FLOWER": patches = new int[] {VarbitID.FARMING_TRANSMIT_H}; break;
                case "ALLOTMENT": patches = new int[] {VarbitID.FARMING_TRANSMIT_C, VarbitID.FARMING_TRANSMIT_D}; break;
                case "CACTUS": patches = new int[] {VarbitID.FARMING_TRANSMIT_F}; break;
                case "FRUIT_TREE": patches = new int[] {VarbitID.FARMING_TRANSMIT_K}; break;
                case "CELASTRUS": patches = new int[] {VarbitID.FARMING_TRANSMIT_L}; break;
                case "REDWOOD": patches = new int[] {VarbitID.FARMING_TRANSMIT_I}; break;
                default: return Optional.empty();
            }
            Integer precision = optionalNumber(read(profile, TimeTrackingConfig.FARM_TICK_OFFSET_PRECISION));
            Integer offset = optionalNumber(read(profile, TimeTrackingConfig.FARM_TICK_OFFSET));
            ContractTimer.Prediction earliest = null;
            for (int patch : patches)
            {
                Optional<ContractTimer.Prediction> prediction = contractTimer.predict(item, contract.patch,
                    read(profile, FARMING_GUILD + "." + patch), now, precision, offset);
                if (prediction.isPresent() && (earliest == null || prediction.get().readyAt < earliest.readyAt))
                {
                    earliest = prediction.get();
                }
            }
            return Optional.ofNullable(earliest);
        }

        private Optional<BirdHouseTimer.Run> predictBirdhouses(String profile, long now)
        {
            String[] records = new String[BIRD_LOCATIONS.length];
            for (int i = 0; i < records.length; i++)
            {
                records[i] = read(profile, TimeTrackingConfig.BIRD_HOUSE + "." + BIRD_LOCATIONS[i]);
            }
            return BirdHouseTimer.run(records, BIRD_LOCATIONS, now);
        }

        private boolean enabled(DeliveryLedger.Channel channel)
        {
            return channel == DeliveryLedger.Channel.DISCORD ? config.discordNotifications() : config.telegramNotifications();
        }

        private AlertPhase due(long now, long readyAt)
        {
            return AlertPhase.due(now, readyAt, config.notifyBeforeReady(), config.minutesBeforeReady());
        }

        private SkillingNotification alert(SkillingNotification ready, AlertPhase phase, long now, long readyAt)
        {
            return phase == AlertPhase.EARLY ? ready.early(now, readyAt) : ready;
        }

        private boolean retryAllowed(String retryKey, DeliveryLedger.Channel channel, long now)
        {
            return now >= retries.getOrDefault(retryKey, 0L) && now >= retries.getOrDefault("service." + channel, 0L);
        }

        private void sendContract(String profile, String player, int item)
        {
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (!account.matches(ledger, profile))
                {
                    return;
                }
                if (!enabled(channel) || !config.notifyWhenReady() || number(read(profile, "contract")) != item)
                {
                    continue;
                }
                long checkedAt = Instant.now().getEpochSecond();
                Optional<ContractTimer.Prediction> current = predictContract(profile, item, checkedAt);
                if (!current.isPresent())
                {
                    return;
                }
                ContractTimer.Prediction prediction = current.get();
                AlertPhase phase = due(checkedAt, prediction.readyAt);
                if (phase == null || ledger.delivered(profile, channel, phase))
                {
                    continue;
                }
                String retryKey = profile + ".contract." + channel + "." + phase;
                if (!retryAllowed(retryKey, channel, checkedAt))
                {
                    continue;
                }
                SkillingNotification message = SkillingNotification.contract(player, prediction.crop, item, prediction.healthCheckRequired);
                if (deliver(profile, channel, retryKey, alert(message, phase, checkedAt, prediction.readyAt), checkedAt))
                {
                    ledger.markDelivered(profile, channel, phase);
                    ledgerDirty = true;
                    if (!flushLedger())
                    {
                        return;
                    }
                }
            }
        }

        private void sendBirdhouses(String profile, String player, BirdHouseTimer.Run run)
        {
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (!account.matches(ledger, profile))
                {
                    return;
                }
                if (!enabled(channel) || !config.notifyBirdhouses())
                {
                    continue;
                }
                long checkedAt = Instant.now().getEpochSecond();
                Optional<BirdHouseTimer.Run> current = predictBirdhouses(profile, checkedAt);
                if (!current.isPresent() || current.get().seeded.isEmpty() || !sameRun(run, current.get()))
                {
                    return;
                }
                AlertPhase phase = due(checkedAt, current.get().readyAt);
                if (phase == null || ledger.birdhousesDelivered(profile, channel, run, phase))
                {
                    continue;
                }
                String retryKey = profile + ".birdhouse." + channel + "." + phase;
                if (!retryAllowed(retryKey, channel, checkedAt))
                {
                    continue;
                }
                SkillingNotification message = SkillingNotification.birdhouses(player);
                if (deliver(profile, channel, retryKey, alert(message, phase, checkedAt, current.get().readyAt), checkedAt))
                {
                    ledger.markBirdhousesDelivered(profile, channel, run, phase);
                    ledgerDirty = true;
                    if (!flushLedger())
                    {
                        return;
                    }
                }
            }
        }

        private FarmRunTimer.Run predictFarms(FarmType type, String profile, long now)
        {
            Integer precision = optionalNumber(read(profile, TimeTrackingConfig.FARM_TICK_OFFSET_PRECISION));
            Integer offset = optionalNumber(read(profile, TimeTrackingConfig.FARM_TICK_OFFSET));
            return farmTimer.run(type, patch -> read(profile, patch), now, precision, offset);
        }

        private void observeFarms(String profile, FarmRunTimer.Run run)
        {
            for (FarmRunTimer.Observation patch : run.observations)
            {
                if (ledger.observeFarm(profile, patch))
                {
                    ledgerDirty = true;
                }
            }
        }

        private void sendFarms(FarmType type, String profile, String player)
        {
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (!account.matches(ledger, profile))
                {
                    return;
                }
                if (!enabled(channel) || !type.enabled(config))
                {
                    continue;
                }
                long checkedAt = Instant.now().getEpochSecond();
                FarmRunTimer.Run run = predictFarms(type, profile, checkedAt);
                observeFarms(profile, run);
                if (!flushLedger() || run.planted.isEmpty())
                {
                    return;
                }
                AlertPhase phase = due(checkedAt, run.readyAt);
                if (phase == null || ledger.farmsDelivered(profile, channel, run, phase))
                {
                    continue;
                }
                String retryKey = profile + ".farm." + type.name() + "." + channel + "." + phase;
                if (!retryAllowed(retryKey, channel, checkedAt))
                {
                    continue;
                }
                SkillingNotification message = SkillingNotification.farm(player, run);
                if (deliver(profile, channel, retryKey, alert(message, phase, checkedAt, run.readyAt), checkedAt))
                {
                    ledger.markFarmsDelivered(profile, channel, run, phase);
                    ledgerDirty = true;
                    if (!flushLedger())
                    {
                        return;
                    }
                }
            }
        }

        private boolean sameRun(BirdHouseTimer.Run first, BirdHouseTimer.Run second)
        {
            if (first.seeded.size() != second.seeded.size())
            {
                return false;
            }
            for (int i = 0; i < first.seeded.size(); i++)
            {
                BirdHouseTimer.House a = first.seeded.get(i);
                BirdHouseTimer.House b = second.seeded.get(i);
                if (a.location != b.location || !a.cycle().equals(b.cycle()))
                {
                    return false;
                }
            }
            return true;
        }

        private boolean deliver(String profile, DeliveryLedger.Channel channel, String retryKey, SkillingNotification message, long now)
        {
            NotificationSender current = sender;
            if (!active() || current == null || Thread.currentThread().isInterrupted() || !enabled(channel)
                || !account.matches(ledger, profile))
            {
                return false;
            }
            NotificationSender.Result result = current.send(channel, NotificationCredentials.fromConfig(config), message,
                () -> active() && account.matches(ledger, profile));
            if (result.success && active())
            {
                retries.remove(retryKey);
                LOG.debug("Skilling Notifier delivered a {} notification", channel);
                return true;
            }
            if (!account.matches(ledger, profile))
            {
                // A switch is not a service failure; do not delay alerts for the new account.
                return false;
            }
            retries.put(retryKey, now + result.retrySeconds);
            retries.put("service." + channel, now + result.retrySeconds);
            LOG.debug("Skilling Notifier {} delivery failed: {}", channel, result.status);
            return false;
        }

        private boolean flushLedger()
        {
            if (!ledgerDirty)
            {
                return true;
            }
            try
            {
                synchronized (storageLock)
                {
                    if (!active())
                    {
                        return false;
                    }
                    store.save(DELIVERY_FILE, ledger.snapshot());
                    ledgerDirty = false;
                }
                return true;
            }
            catch (IOException | RuntimeException e)
            {
                LOG.debug("Skilling Notifier could not save delivery receipts. Retrying before sending more alerts.");
                return false;
            }
        }

        private void sendTest(DeliveryLedger.Channel channel)
        {
            NotificationSender current = sender;
            if (!active() || current == null || Thread.currentThread().isInterrupted())
            {
                return;
            }
            NotificationSender.Result result = current.sendTest(channel, NotificationCredentials.fromConfig(config), enabled(channel));
            dialog((channel == DeliveryLedger.Channel.DISCORD ? "Discord" : "Telegram") + ": " + result.status);
        }

        private void showStatus()
        {
            long now = Instant.now().getEpochSecond();
            StringBuilder status = new StringBuilder(trackingEnabled() ? "Time Tracking is enabled.\n\n"
                : "Enable RuneLite Time Tracking to record farming, herb and bird house observations.\n\n");
            rememberAccount();
            Optional<RuneScapeProfile> selected = trackedProfile();
            if (!selected.isPresent())
            {
                status.append("No standard OSRS account is being tracked. Log in once with Skilling Notifier enabled.");
            }
            else
            {
                RuneScapeProfile profile = selected.get();
                String key = profile.getKey();
                status.append("Tracked account: ").append(profile.getDisplayName() == null ? "Unknown" : profile.getDisplayName()).append('\n');
                int item = number(read(key, "contract"));
                ContractCatalog.State contract = catalog.contract(item);
                Optional<ContractTimer.Prediction> prediction = predictContract(key, item, now);
                status.append("Contract: ").append(contract == null ? "None / unknown" : contract.name)
                    .append(" - ").append(prediction.isPresent() ? eta(prediction.get().readyAt, now) : "No matching healthy crop recorded").append('\n');
                for (FarmType type : FarmType.values())
                {
                    if (type.enabled(config) || type == FarmType.HERB)
                    {
                        status.append(predictFarms(type, key, now).status(now, ZoneId.systemDefault()));
                    }
                }
                Optional<BirdHouseTimer.Run> houses = predictBirdhouses(key, now);
                status.append("Bird houses: ").append(houses.isPresent()
                    ? houses.get().seeded.size() + " seeded - " + (houses.get().seeded.isEmpty() ? "No active run" : eta(houses.get().readyAt, now))
                    : "Unknown").append('\n');
            }
            flushLedger();
            SwingUtilities.invokeLater(() -> {
                if (!active())
                {
                    return;
                }
                JTextArea content = new JTextArea(status.toString(), 15, 52);
                content.setEditable(false);
                content.setLineWrap(true);
                content.setWrapStyleWord(true);
                JOptionPane.showMessageDialog(null, new JScrollPane(content), "Skilling Notifier status",
                    JOptionPane.INFORMATION_MESSAGE);
            });
        }

        private String eta(long ready, long now)
        {
            long minutes = Math.max(0, (ready - now + 59) / 60);
            return minutes == 0 ? "Estimated ready" : minutes + " minutes remaining (estimated)";
        }

        private void dialog(String message)
        {
            SwingUtilities.invokeLater(() -> {
                if (active())
                {
                    JOptionPane.showMessageDialog(null, message, "Skilling Notifier", JOptionPane.INFORMATION_MESSAGE);
                }
            });
        }
    }
}
