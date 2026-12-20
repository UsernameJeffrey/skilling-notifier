package com.skillingnotifier;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(SkillingNotifierConfig.GROUP)
public interface SkillingNotifierConfig extends Config
{
    String GROUP = "skilling-notifier";
    String WARNING = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers";
    String SYNC_WARNING = "RuneLite may sync this value if profile sync is enabled. Keep it private.";

    @ConfigSection(name = "Timers", description = "Choose which skilling timers to monitor.", position = 0)
    String TIMERS = "timers";

    @ConfigSection(name = "Discord", description = "Configure Discord webhook notifications.", position = 1)
    String DISCORD = "discord";

    @ConfigSection(name = "Telegram", description = "Configure Telegram bot notifications.", position = 2)
    String TELEGRAM = "telegram";

    @ConfigItem(keyName = "notifyWhenReady", name = "Notify when contract ready",
        description = "Send a notification when the matching Farming Guild crop is estimated ready.", position = 0, section = TIMERS)
    default boolean notifyWhenReady()
    {
        return true;
    }

    @ConfigItem(keyName = "notifyBirdhouses", name = "Notify when bird houses ready",
        description = "Send one alert when all seeded bird houses in a tracked Fossil Island run are estimated ready.", position = 1, section = TIMERS)
    default boolean notifyBirdhouses()
    {
        return false;
    }

    @ConfigItem(keyName = "notifyHerbs", name = "Notify when herbs ready",
        description = "Send one alert when healthy planted herbs recorded by Time Tracking are estimated ready.", position = 2, section = TIMERS)
    default boolean notifyHerbs()
    {
        return false;
    }

    @ConfigItem(keyName = "showStatus", name = "Show tracked timers",
        description = "Tick to see timers for the current or most recently used account.", position = 3, section = TIMERS)
    default boolean showStatus()
    {
        return false;
    }

    @ConfigItem(keyName = "discordNotifications", name = "Discord notifications",
        description = "Send notifications, including your OSRS username, to your configured Discord webhook.", warning = WARNING, position = 0, section = DISCORD)
    default boolean discordNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "discordWebhook", name = "Webhook URL",
        description = "Enter a valid HTTPS webhook URL from discord.com. " + SYNC_WARNING,
        secret = true, position = 1, section = DISCORD)
    default String discordWebhook()
    {
        return "";
    }

    @ConfigItem(keyName = "discordUserId", name = "Discord User ID (optional)",
        description = "Enter your numeric Discord User ID for a personal @mention on each notification (including tests). Leave blank to disable. " + SYNC_WARNING,
        secret = true, position = 2, section = DISCORD)
    default String discordUserId()
    {
        return "";
    }

    @ConfigItem(keyName = "sendDiscordTest", name = "Send test message",
        description = "Tick to send one test message to Discord. Discord notifications must be enabled.", position = 3, section = DISCORD)
    default boolean sendDiscordTest()
    {
        return false;
    }

    @ConfigItem(keyName = "telegramNotifications", name = "Telegram notifications",
        description = "Send notifications, including your OSRS username, to your configured Telegram bot.", warning = WARNING, position = 0, section = TELEGRAM)
    default boolean telegramNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "telegramBotToken", name = "Bot Token",
        description = "Enter the bot token from BotFather. " + SYNC_WARNING, secret = true, position = 1, section = TELEGRAM)
    default String telegramBotToken()
    {
        return "";
    }

    @ConfigItem(keyName = "telegramChatId", name = "Chat ID",
        description = "Enter the numeric Telegram chat ID, including a minus sign for negative group IDs. " + SYNC_WARNING,
        secret = true, position = 2, section = TELEGRAM)
    default String telegramChatId()
    {
        return "";
    }

    @ConfigItem(keyName = "sendTelegramTest", name = "Send test message",
        description = "Tick to send one test message to Telegram. Telegram notifications must be enabled.", position = 3, section = TELEGRAM)
    default boolean sendTelegramTest()
    {
        return false;
    }
}
