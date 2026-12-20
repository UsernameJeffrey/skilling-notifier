package com.skillingnotifier;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.awt.GridLayout;
import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneScapeProfile;
import net.runelite.client.config.RuneScapeProfileType;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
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
    description = "Discord and Telegram notifications for farming contracts and bird houses",
    tags = {"farming", "contract", "birdhouse", "hunter", "discord", "telegram", "notification"}
)
public class SkillingNotifierPlugin extends Plugin
{
    private static final Logger LOG = LoggerFactory.getLogger(SkillingNotifierPlugin.class);
    private static final String TRACKING = TimeTrackingConfig.CONFIG_GROUP;
    private static final String CREDENTIALS_FILE = "credentials.properties";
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

    private final class Session
    {
        private volatile ScheduledExecutorService worker;
        private ScheduledFuture<?> timerTask;
        private volatile NotificationSender sender;
        private LocalStore store;
        private ContractCatalog catalog;
        private ContractTimer contractTimer;
        private DeliveryLedger ledger;
        private NotificationCredentials credentials;
        private boolean ledgerDirty;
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
                        credentials = NotificationCredentials.from(store.load(CREDENTIALS_FILE));
                        ledger = new DeliveryLedger(store.load(DELIVERY_FILE));
                    }
                    ledgerDirty = false;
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

        void onConfigChanged(ConfigChanged event)
        {
            if (TRACKING.equals(event.getGroup()) && "contract".equals(event.getKey()) && event.getProfile() != null)
            {
                String profileKey = event.getProfile();
                int newItem = number(event.getNewValue());
                submit(() -> {
                    if (ledger != null && ledger.observe(profileKey, newItem))
                    {
                        ledgerDirty = true;
                        flushLedger();
                    }
                });
                return;
            }
            if (!SkillingNotifierConfig.GROUP.equals(event.getGroup()))
            {
                return;
            }
            String key = event.getKey();
            if (("openSettings".equals(key) || "sendTest".equals(key) || "showStatus".equals(key))
                && Boolean.parseBoolean(event.getNewValue()))
            {
                configManager.setConfiguration(SkillingNotifierConfig.GROUP, key, false);
                submit(() -> {
                    if (ledger == null)
                    {
                        dialog("Skilling Notifier could not load its local data. Check the RuneLite log.");
                    }
                    else if ("openSettings".equals(key))
                    {
                        openSettings();
                    }
                    else if ("sendTest".equals(key))
                    {
                        sendTest();
                    }
                    else
                    {
                        showStatus();
                    }
                });
            }
            else if ("discordNotifications".equals(key) || "telegramNotifications".equals(key))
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
            if (ledger == null || !active() || !trackingEnabled())
            {
                return;
            }
            try
            {
                if (!flushLedger())
                {
                    return;
                }
                long now = Instant.now().getEpochSecond();
                for (RuneScapeProfile profile : configManager.getRSProfiles())
                {
                    if (!active() || Thread.currentThread().isInterrupted())
                    {
                        return;
                    }
                    if (profile.getType() != RuneScapeProfileType.STANDARD)
                    {
                        continue;
                    }
                    String key = profile.getKey();
                    if (key == null)
                    {
                        continue;
                    }
                    int item = number(read(key, "contract"));
                    if (ledger.observe(key, item))
                    {
                        ledgerDirty = true;
                        if (!flushLedger())
                        {
                            return;
                        }
                    }
                    if (config.notifyWhenReady() && item > 0)
                    {
                        Optional<ContractTimer.Prediction> ready = predictContract(key, item, now);
                        if (ready.isPresent() && ready.get().ready(now))
                        {
                            sendContract(key, item, ready.get(), now);
                        }
                    }
                    if (config.notifyBirdhouses())
                    {
                        Optional<BirdHouseTimer.Run> run = predictBirdhouses(key, now);
                        if (run.isPresent() && run.get().ready(now))
                        {
                            sendBirdhouses(key, run.get(), now);
                        }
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

        private String label(String profile)
        {
            String label = ledger.profileLabel(profile);
            ledgerDirty = true;
            return label;
        }

        private void sendContract(String profile, int item, ContractTimer.Prediction prediction, long now)
        {
            String context = prediction.healthCheckRequired ? "Check health" : "Harvest";
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (!enabled(channel) || ledger.delivered(profile, channel)
                    || number(read(profile, "contract")) != item)
                {
                    continue;
                }
                String retryKey = profile + ".contract." + channel;
                if (now < retries.getOrDefault(retryKey, 0L) || now < retries.getOrDefault("service." + channel, 0L))
                {
                    continue;
                }
                long checkedAt = Instant.now().getEpochSecond();
                Optional<ContractTimer.Prediction> current = predictContract(profile, item, checkedAt);
                if (!current.isPresent() || !current.get().ready(checkedAt))
                {
                    return;
                }
                String message = "Farming contract ready (estimated)\n"
                    + label(profile) + " | Farming Guild\nContract: " + prediction.crop
                    + "\nNext step: " + context + "\nCheck the crop in game to confirm.";
                if (deliver(channel, retryKey, message, now))
                {
                    ledger.markDelivered(profile, channel);
                    ledgerDirty = true;
                    if (!flushLedger())
                    {
                        return;
                    }
                }
            }
        }

        private void sendBirdhouses(String profile, BirdHouseTimer.Run run, long now)
        {
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (!enabled(channel) || ledger.birdhousesDelivered(profile, channel, run))
                {
                    continue;
                }
                String retryKey = profile + ".birdhouse." + channel;
                if (now < retries.getOrDefault(retryKey, 0L) || now < retries.getOrDefault("service." + channel, 0L))
                {
                    continue;
                }
                // Re-read observations before delivery to avoid sending for a run dismantled meanwhile.
                Optional<BirdHouseTimer.Run> current = predictBirdhouses(profile, Instant.now().getEpochSecond());
                if (!current.isPresent() || !current.get().ready(Instant.now().getEpochSecond())
                    || !sameRun(run, current.get()))
                {
                    return;
                }
                String message = "Bird houses ready (estimated)\n" + label(profile)
                    + " | Fossil Island\nAll " + run.seeded.size() + " tracked seeded bird houses are ready to dismantle.";
                if (deliver(channel, retryKey, message, now))
                {
                    ledger.markBirdhousesDelivered(profile, channel, run);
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

        private boolean deliver(DeliveryLedger.Channel channel, String retryKey, String message, long now)
        {
            NotificationSender current = sender;
            if (!active() || current == null || Thread.currentThread().isInterrupted())
            {
                return false;
            }
            NotificationSender.Result result = current.send(channel, credentials, message);
            if (result.success && active())
            {
                retries.remove(retryKey);
                LOG.debug("Skilling Notifier delivered a {} notification", channel);
                return true;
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

        private void openSettings()
        {
            NotificationCredentials existing = credentials;
            SwingUtilities.invokeLater(() -> {
                if (!active())
                {
                    return;
                }
                JPasswordField webhook = new JPasswordField(existing.webhook, 35);
                JPasswordField token = new JPasswordField(existing.botToken, 35);
                JTextField chat = new JTextField(existing.chatId, 35);
                JPanel fields = new JPanel(new GridLayout(0, 1, 0, 5));
                fields.add(new JLabel("Discord webhook URL (discord.com)"));
                fields.add(webhook);
                fields.add(new JLabel("Telegram bot token"));
                fields.add(token);
                fields.add(new JLabel("Telegram chat ID"));
                fields.add(chat);
                fields.add(new JLabel("Credentials stay in the local RuneLite plugin data folder."));
                while (JOptionPane.showConfirmDialog(null, fields, "Skilling Notifier settings",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION)
                {
                    NotificationCredentials edited = new NotificationCredentials(new String(webhook.getPassword()),
                        new String(token.getPassword()), chat.getText());
                    String error = edited.validate();
                    if (error != null)
                    {
                        JOptionPane.showMessageDialog(null, error, "Invalid settings", JOptionPane.WARNING_MESSAGE);
                        continue;
                    }
                    submit(() -> {
                        try
                        {
                            synchronized (storageLock)
                            {
                                if (!active())
                                {
                                    return;
                                }
                                store.save(CREDENTIALS_FILE, edited.properties());
                                credentials = edited;
                            }
                            retries.clear();
                            dialog("Settings saved locally. Enable Discord and/or Telegram to receive notifications.");
                        }
                        catch (IOException | RuntimeException e)
                        {
                            dialog("Could not save credentials. Your previous settings remain active.");
                        }
                    });
                    break;
                }
                webhook.setText("");
                token.setText("");
            });
        }

        private void sendTest()
        {
            StringBuilder result = new StringBuilder();
            for (DeliveryLedger.Channel channel : DeliveryLedger.Channel.values())
            {
                if (enabled(channel))
                {
                    NotificationSender.Result delivery = sender.send(channel, credentials,
                        "Skilling Notifier: test notification. Your notification channel is working.");
                    result.append(channel).append(": ").append(delivery.status).append('\n');
                }
            }
            dialog(result.length() == 0 ? "Enable Discord and/or Telegram first." : result.toString());
        }

        private void showStatus()
        {
            long now = Instant.now().getEpochSecond();
            StringBuilder status = new StringBuilder(trackingEnabled() ? "Time Tracking is enabled.\n\n"
                : "Enable RuneLite Time Tracking to record farming and bird house observations.\n\n");
            for (RuneScapeProfile profile : configManager.getRSProfiles())
            {
                if (profile.getType() != RuneScapeProfileType.STANDARD || profile.getKey() == null)
                {
                    continue;
                }
                String key = profile.getKey();
                status.append(label(key)).append(": ").append(profile.getDisplayName()).append('\n');
                int item = number(read(key, "contract"));
                ContractCatalog.State contract = catalog.contract(item);
                Optional<ContractTimer.Prediction> prediction = predictContract(key, item, now);
                status.append("Contract: ").append(contract == null ? "None / unknown" : contract.name)
                    .append(" - ").append(prediction.isPresent() ? eta(prediction.get().readyAt, now) : "No matching healthy crop recorded").append('\n');
                Optional<BirdHouseTimer.Run> houses = predictBirdhouses(key, now);
                status.append("Bird houses: ").append(houses.isPresent()
                    ? houses.get().seeded.size() + " seeded - " + (houses.get().seeded.isEmpty() ? "No active run" : eta(houses.get().readyAt, now))
                    : "Unknown").append("\n\n");
            }
            flushLedger();
            SwingUtilities.invokeLater(() -> {
                if (!active())
                {
                    return;
                }
                JTextArea content = new JTextArea(status.toString(), 12, 45);
                content.setEditable(false);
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
