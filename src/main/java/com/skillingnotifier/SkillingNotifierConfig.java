package com.skillingnotifier;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(SkillingNotifierConfig.GROUP)
public interface SkillingNotifierConfig extends Config
{
    String GROUP = "skilling-notifier";
    String WARNING = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers";
    String SYNC_WARNING = "RuneLite may sync this value if profile sync is enabled. Keep it private.";

    @ConfigSection(name = "Tracking", description = "Choose which farming and bird house timers to monitor.", position = 0)
    String TIMERS = "timers";

    @ConfigSection(name = "Notification settings", description = "Configure Discord, Telegram and advance reminders.", position = 1)
    String NOTIFICATIONS = "notifications";

    @ConfigItem(keyName = "notifyWhenReady", name = "Farming contracts",
        description = "Send a notification when the matching Farming Guild crop is estimated ready.", position = 0, section = TIMERS)
    default boolean notifyWhenReady()
    {
        return true;
    }

    @ConfigItem(keyName = "notifyBirdhouses", name = "Bird houses",
        description = "Send one alert when all seeded bird houses in a tracked Fossil Island run are estimated ready.", position = 1, section = TIMERS)
    default boolean notifyBirdhouses()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyHerbs", name = "Herb run",
        description = "Send one alert when healthy planted herbs recorded by Time Tracking are estimated ready.", position = 2, section = TIMERS)
    default boolean notifyHerbs()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyTrees", name = "Tree patches",
        description = "Notify when all recorded healthy planted trees are estimated ready.", warning = WARNING, position = 3, section = TIMERS)
    default boolean notifyTrees()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyFruitTrees", name = "Fruit tree patches",
        description = "Notify when all recorded healthy planted fruit trees are estimated ready.", warning = WARNING, position = 4, section = TIMERS)
    default boolean notifyFruitTrees()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyHardwoodTrees", name = "Hardwood trees",
        description = "Notify when all recorded healthy planted hardwood trees are estimated ready.", warning = WARNING, position = 5, section = TIMERS)
    default boolean notifyHardwoodTrees()
    {
        return false;
    }

    @ConfigItem(keyName = "notifySeaweed", name = "Seaweed patches",
        description = "Notify when all recorded healthy planted seaweed patches are estimated ready.", warning = WARNING, position = 6, section = TIMERS)
    default boolean notifySeaweed()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyCactus", name = "Cactus patches",
        description = "Notify when all recorded healthy planted cactus patches are estimated ready.", warning = WARNING, position = 7, section = TIMERS)
    default boolean notifyCactus()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyCalquat", name = "Calquat patches",
        description = "Notify when all recorded healthy planted calquat trees are estimated ready.", warning = WARNING, position = 8, section = TIMERS)
    default boolean notifyCalquat()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyCrystalTree", name = "Crystal tree patches",
        description = "Notify when all recorded healthy planted crystal trees are estimated ready.", warning = WARNING, position = 9, section = TIMERS)
    default boolean notifyCrystalTree()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyCelastrus", name = "Celastrus patch",
        description = "Notify when all recorded healthy planted celastrus trees are estimated ready.", warning = WARNING, position = 10, section = TIMERS)
    default boolean notifyCelastrus()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyRedwood", name = "Redwood patch",
        description = "Notify when all recorded healthy planted redwood trees are estimated ready.", warning = WARNING, position = 11, section = TIMERS)
    default boolean notifyRedwood()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyHops", name = "Hops patches",
        description = "Notify when all recorded healthy planted hops are estimated ready.", warning = WARNING, position = 12, section = TIMERS)
    default boolean notifyHops()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyFlowers", name = "Flower patches",
        description = "Notify when all recorded healthy planted flowers are estimated ready.", warning = WARNING, position = 13, section = TIMERS)
    default boolean notifyFlowers()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyAllotments", name = "Allotment patches",
        description = "Notify when all recorded healthy planted allotments are estimated ready.", warning = WARNING, position = 14, section = TIMERS)
    default boolean notifyAllotments()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyBushes", name = "Bush patches",
        description = "Notify when all recorded healthy planted bushes are estimated ready.", warning = WARNING, position = 15, section = TIMERS)
    default boolean notifyBushes()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyMushroom", name = "Mushroom patch",
        description = "Notify when all recorded healthy planted mushrooms are estimated ready.", warning = WARNING, position = 16, section = TIMERS)
    default boolean notifyMushroom()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyBelladonna", name = "Belladonna patches",
        description = "Notify when all recorded healthy planted belladonna patches are estimated ready.", warning = WARNING, position = 17, section = TIMERS)
    default boolean notifyBelladonna()
    {
        return false;
    }

    @ConfigItem(keyName = "showStatus", name = "Show tracked timers",
        description = "Tick to see timers for the current or most recently used account.", position = 18, section = TIMERS)
    default boolean showStatus()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyBeforeReady", name = "Notify before ready",
        description = "Send one advance reminder on enabled notification channels, in addition to the ready notification.", warning = WARNING, position = 0, section = NOTIFICATIONS)
    default boolean notifyBeforeReady()
    {
        return false;
    }

    @Range(min = 1, max = 120)
    @ConfigItem(keyName = "minutesBeforeReady", name = "Minutes before ready",
        description = "How many minutes in advance to send a reminder (1–120).", position = 1, section = NOTIFICATIONS)
    default int minutesBeforeReady()
    {
        return 10;
    }

    @ConfigItem(keyName = "discordNotifications", name = "Discord notifications",
        description = "Send notifications, including your OSRS username, to your configured Discord webhook.", warning = WARNING, position = 2, section = NOTIFICATIONS)
    default boolean discordNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "discordWebhook", name = "Discord Webhook URL",
        description = "Enter a valid HTTPS webhook URL from discord.com. " + SYNC_WARNING,
        secret = true, position = 3, section = NOTIFICATIONS)
    default String discordWebhook()
    {
        return "";
    }

    @ConfigItem(keyName = "discordUserId", name = "Discord User ID (optional)",
        description = "Enter your numeric Discord User ID for a personal @mention on each notification (including tests). Leave blank to disable. " + SYNC_WARNING,
        secret = true, position = 4, section = NOTIFICATIONS)
    default String discordUserId()
    {
        return "";
    }

    @ConfigItem(keyName = "sendDiscordTest", name = "Send Discord test message",
        description = "Tick to send one test message to Discord. Discord notifications must be enabled.", position = 5, section = NOTIFICATIONS)
    default boolean sendDiscordTest()
    {
        return false;
    }

    @ConfigItem(keyName = "telegramNotifications", name = "Telegram notifications",
        description = "Send notifications, including your OSRS username, to your configured Telegram bot.", warning = WARNING, position = 6, section = NOTIFICATIONS)
    default boolean telegramNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "telegramBotToken", name = "Telegram Bot Token",
        description = "Enter the bot token from BotFather. " + SYNC_WARNING, secret = true, position = 7, section = NOTIFICATIONS)
    default String telegramBotToken()
    {
        return "";
    }

    @ConfigItem(keyName = "telegramChatId", name = "Telegram Chat ID",
        description = "Enter the numeric Telegram chat ID, including a minus sign for negative group IDs. " + SYNC_WARNING,
        secret = true, position = 8, section = NOTIFICATIONS)
    default String telegramChatId()
    {
        return "";
    }

    @ConfigItem(keyName = "sendTelegramTest", name = "Send Telegram test message",
        description = "Tick to send one test message to Telegram. Telegram notifications must be enabled.", position = 9, section = NOTIFICATIONS)
    default boolean sendTelegramTest()
    {
        return false;
    }
}
