package com.skillingnotifier;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(SkillingNotifierConfig.GROUP)
public interface SkillingNotifierConfig extends Config
{
    String GROUP = "skilling-notifier";
    String WARNING = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers";

    @ConfigItem(keyName = "notifyWhenReady", name = "Notify when contract ready",
        description = "Send a notification when the matching Farming Guild crop is estimated ready.", position = 0)
    default boolean notifyWhenReady()
    {
        return true;
    }

    @ConfigItem(keyName = "notifyBirdhouses", name = "Notify when bird houses ready",
        description = "Send one alert when all seeded bird houses in a tracked Fossil Island run are estimated ready.",
        position = 1)
    default boolean notifyBirdhouses()
    {
        return false;
    }

    @ConfigItem(keyName = "discordNotifications", name = "Discord notifications",
        description = "Send the crop name, contract or bird house readiness to your configured Discord webhook.",
        warning = WARNING, position = 2)
    default boolean discordNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "telegramNotifications", name = "Telegram notifications",
        description = "Send the crop name, contract or bird house readiness to your configured Telegram bot.",
        warning = WARNING, position = 3)
    default boolean telegramNotifications()
    {
        return false;
    }

    @ConfigItem(keyName = "openSettings", name = "Configure Discord / Telegram",
        description = "Tick to open the locally stored notification credentials. No secrets are added to RuneLite's synced configuration.",
        position = 4)
    default boolean openSettings()
    {
        return false;
    }

    @ConfigItem(keyName = "sendTest", name = "Send test notification",
        description = "Tick to send a one-time test to each enabled service. No OSRS data is included in the test.",
        position = 5)
    default boolean sendTest()
    {
        return false;
    }

    @ConfigItem(keyName = "showStatus", name = "Show tracked timers",
        description = "Tick to see local per-account contract and bird house status.", position = 6)
    default boolean showStatus()
    {
        return false;
    }
}
