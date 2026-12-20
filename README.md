# Skilling Notifier

Receive opt-in Discord and Telegram notifications from RuneLite when Farming Guild contracts or Fossil Island bird house runs are estimated ready.

## Features

- Farming contracts: detects the current contract and a matching healthy Farming Guild crop, including both allotment patches.
- Bird houses: sends one grouped alert when all known seeded houses in a tracked run are due.
- Works while RuneLite is open, including at the login screen, using the last observations recorded in the built-in Time Tracking plugin.
- Independent Discord and Telegram toggles, local credential settings, a test notification and a tracked-timer status window.
- Per-account and per-channel delivery receipts, retained across restarts. Multiple saved standard-game profiles are supported.
- No server operated by the plugin author. No gameplay input or automation.

## Setup

1. Enable the built-in **Time Tracking** plugin; it records farming patch and bird house observations. Visit the Farming Guild with an active contract and/or the Fossil Island bird houses after setting them up, so Time Tracking has the relevant data.
2. Open **Skilling Notifier** in the configuration panel.
3. Tick **Configure Discord / Telegram** to open the local credentials dialog.
   - Discord: in your Discord server's channel integrations, create a webhook and paste its HTTPS URL from discord.com.
   - Telegram: create a bot with BotFather, start a conversation with the bot, and enter its bot token and your numeric chat ID. Keep these private. A private bot conversation or a group in which the bot can send is supported.
4. Save the settings. Enable Discord and/or Telegram, and choose **Notify when contract ready** and/or **Notify when bird houses ready**.
5. Tick **Send test notification**. The plugin reports the result separately for each enabled service.
6. Tick **Show tracked timers** to inspect the local status and match each anonymous profile label to your account.

## Example notifications

```
Farming contract ready (estimated)
Profile 1 | Farming Guild
Contract: Maple
Next step: Check health
Check the crop in game to confirm.
```

```
Bird houses ready (estimated)
Profile 1 | Fossil Island
All 4 tracked seeded bird houses are ready to dismantle.
```

## Privacy and limitations

Both external notification services are disabled by default. Once enabled, the plugin sends notification text directly to Discord (discord.com) or Telegram (api.telegram.org) via HTTPS. The requested service receives your IP address, the anonymous local profile label, crop name or bird house count, location category, and estimated readiness. It receives the credentials needed for that service as part of the authenticated request. Test messages contain no OSRS data.

Account names and RuneScape profile identifiers remain local. The webhook, bot token and chat ID are written to the plugin's private local data directory, not RuneLite's synced configuration. The credential file is not encrypted; protect access to your computer. The ordinary on/off configuration follows RuneLite's normal configuration behavior.

The plugin only supports standard OSRS profiles, not Leagues/deadman modes. It does not retrieve live data while you are logged out, away from a patch, or on another device. Like Time Tracking, growth and bird house ready times are estimates. Crops may become diseased or die without the plugin knowing; the message always says estimated. A health-checked tree or already handled crop is excluded according to the RuneLite contract logic. Missing/malformed observations do not produce alerts.

RuneLite must remain open. No messages are sent while the plugin or client is closed. When reopened, saved timers can produce an overdue alert, unless that cycle was already notified. A contract completed and reassigned to the same crop while no observation is recorded may not be distinguishable from the previous contract. A connection failure after a server accepted a message can cause a retry duplicate because neither endpoint offers a shared client-side idempotency guarantee.

## Development

- Java 11 target, Gradle wrapper and official RuneLite external plugin template.
- Tested against the published RuneLite client and API version 1.13.10.
- Run `./gradlew clean build` on macOS/Linux, or `gradlew.bat clean build` on Windows.
- Launch the development client with `./gradlew run` or the Gradle run task in IntelliJ.
- For a Jagex account, follow [Using Jagex Accounts](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts).
- The test and production code never sends clicks or interacts with the game automatically.

The generated contract catalog is pinned to RuneLite 1.13.10. To refresh it after reviewing an upstream version change, run `python3 tools/generate_catalog.py` with a JDK installed and rerun the tests. The developer-only generator is not included in the plugin JAR or executed at runtime. See THIRD-PARTY-NOTICES.txt and REFERENCE-NOTICES.txt for upstream attribution.

## In-game acceptance checklist

- Enable Time Tracking and this plugin in the development client.
- Configure a Discord webhook and/or Telegram bot, and confirm the explicit test message.
- Request or review a farming contract, plant the correct crop, and check that Show tracked timers agrees with Time Tracking.
- Confirm a crop ready notification, including when logged out with RuneLite still open.
- Confirm a diseased, dead, wrong or health-checked crop does not cause a new alert when accurately observed.
- Plant and seed all four bird houses, verify one notification after the last is due, and repeat another run.
- Disable one notification channel, switch profiles, log out, and restart the client; verify no extra alerts for previously notified cycles.
- Recheck the local status after changing the contract or replacing bird houses.
