# Skilling Notifier

![Skilling Notifier icon](icon.png)

Receive Discord and Telegram notifications from RuneLite when your Farming Guild contract or Fossil Island bird house run is estimated to be ready.

## Features

- **Farming contracts:** get a notification when the matching Farming Guild crop is estimated to be ready to harvest or check health.
- **Bird house runs:** get one notification when all tracked, seeded bird houses in a run are estimated to be ready.
- Notifications while logged out, if RuneLite remains open.
- Independent Discord and Telegram settings.
- Tracked timers and saved delivery history for multiple OSRS accounts.

## Getting started

Install **Skilling Notifier** from the RuneLite Plugin Hub once approved.

1. Enable **Time Tracking**, the built-in RuneLite plugin.
2. Enable **Skilling Notifier** and open its settings.
3. For farming contracts, visit the Farming Guild with an active contract and the matching crop so Time Tracking can record it.
4. For bird house runs, visit all four Fossil Island bird house locations after setting up and seeding your houses.
5. Follow the Discord and/or Telegram setup below.
6. Enable **Notify when contract ready**, **Notify when bird houses ready**, or both.

## Discord setup

### Create a Discord Webhook

1. In your Discord server, right-click the channel you want notifications in.
2. Click **Edit Channel → Integrations → Webhooks → New Webhook**.
3. Give it a name (e.g. "Skilling Notifier") and click **Copy Webhook URL**.

You need permission to manage webhooks. See the [Discord webhook guide](https://support.discord.com/hc/en-us/articles/228383668-Intro-to-Webhooks).

### Configure Discord in RuneLite

1. Open the **Skilling Notifier** settings.
2. Tick **Configure Discord / Telegram**.
3. Paste your webhook URL into **Discord webhook URL (discord.com)** and click **OK**.
4. Enable **Discord notifications**.
5. Tick **Send test notification** to check that a message arrives in your Discord channel.

Keep your webhook URL private. Anyone with the URL can use it to post messages through that webhook.

## Telegram setup

### Create a Telegram Bot

1. Open Telegram and search for [@BotFather](https://t.me/BotFather).
2. Send `/newbot`.
3. Choose a display name (e.g. "Skilling Notifier") and a unique username ending in `bot`.
4. Copy the bot token provided by BotFather and keep it private.
5. Open your new bot and tap **Start** or send `/start`.

See the [official Telegram bot guide](https://core.telegram.org/bots/features#creating-a-new-bot) for more information.

### Find your Telegram Chat ID

For a private bot conversation, your chat ID is your numeric Telegram user ID.

1. Open [@userinfobot](https://t.me/userinfobot) in Telegram.
2. Tap **Start** and copy the numeric ID it returns.

@userinfobot is a third-party bot, not an official Telegram service. Never give it your bot token.

Alternatively, use your own bot and Telegram's official [getUpdates](https://core.telegram.org/bots/api#getupdates) API:

1. Send `/start` to your bot. For a group, add the bot, allow it to send messages, and send `/start@YourBotUsername` in the group.
2. In a private browser window, open `https://api.telegram.org/bot<YOUR_BOT_TOKEN>/getUpdates`, replacing `<YOUR_BOT_TOKEN>` with your own token.
3. Find the numeric `message.chat.id` for the conversation you want to use. Include the minus sign for a negative group ID.
4. Close the private browser window. Never share the URL or screenshots containing the token.

### Configure Telegram in RuneLite

1. Open the **Skilling Notifier** settings.
2. Tick **Configure Discord / Telegram**.
3. Enter your **Telegram bot token** and **Telegram chat ID**, then click **OK**.
4. Enable **Telegram notifications**.
5. Tick **Send test notification** to confirm that your Telegram bot sends a message.

## Notification settings

| Setting | What it does |
| --- | --- |
| Notify when contract ready | Enable farming contract notifications. |
| Notify when bird houses ready | Enable grouped bird house run notifications. |
| Discord notifications | Send enabled alerts to your Discord webhook. |
| Telegram notifications | Send enabled alerts to your Telegram bot. |
| Configure Discord / Telegram | Open the local credentials dialog to update your settings. |
| Send test notification | Send a test message to each enabled service and show the result. |
| Show tracked timers | Check estimated readiness and match local profile labels to your accounts. |

Discord and Telegram are both disabled by default. You can enable either service independently.

## Example notifications

**Farming contract**

```text
Farming contract ready (estimated)
Profile 1 | Farming Guild
Contract: Maple
Next step: Check health
Check the crop in game to confirm.
```

**Bird house run**

```text
Bird houses ready (estimated)
Profile 1 | Fossil Island
All 4 tracked seeded bird houses are ready to dismantle.
```

## Troubleshooting

- **No notifications?** Keep RuneLite open, enable Time Tracking and an alert/service, and use **Send test notification**.
- **Discord test fails?** Make sure the webhook still exists and the complete URL starts with `https://discord.com/api/`.
- **Telegram test fails?** Check the bot token and numeric chat ID. Start a conversation with your own bot first, or check its permission to send messages in the target group.
- **Contract missing?** Visit the Farming Guild and check the matching crop in Time Tracking.
- **Bird houses not tracked?** Visit all four locations, check their Time Tracking status and seed your houses.
- Use **Show tracked timers** to check what the plugin has recorded.

## Important information

- **RuneLite must remain open.** When restarted, overdue saved timers may trigger an alert if not already notified.
- Timers are estimates from Time Tracking. Crops may become diseased or die without a new observation. Confirm readiness in game.
- All four bird house locations must be recorded, even if you seed fewer than four houses.
- Only standard OSRS profiles are supported, not Leagues or Deadman. Data is not updated live when logged out, away from a patch or playing on another device.
- A same-crop reassignment without an observation can be missed. Network failures can occasionally cause a duplicate alert.
- The plugin only sends notifications. It does not automate gameplay or perform any in-game actions.

## Privacy and security

- Alerts are sent directly over HTTPS to Discord (`discord.com`) or Telegram (`api.telegram.org`). No server operated by the plugin author or other intermediary is used. Both services are disabled by default; the plugin only contacts a service after you enable it.
- **Why does RuneLite show an IP address warning?** The receiving service can see the public IP address used for the connection, as with any normal internet request. Skilling Notifier does not actively collect your IP address or include it in notification messages. RuneLite requires a warning when a plugin communicates with external services.
- The enabled service receives your anonymous profile label, location, crop and next step or bird house count, estimated readiness and the credentials needed for delivery. Test messages contain no OSRS data.
- Account names and profile identifiers remain local. **Show tracked timers** displays the link between anonymous labels and accounts.
- Credentials are stored in the local RuneLite plugin data directory, not synced configuration. The file is not encrypted. Protect access to your computer. On/off settings follow RuneLite's normal configuration behavior.

## Feedback and issues

Found a bug or have an idea for another skilling notification? [Open an issue](https://github.com/UsernameJeffrey/skilling-notifier/issues). Please do not include your webhook URL, bot token or other private information.

## License

[BSD 2-Clause License](LICENSE). See [third-party notices](THIRD-PARTY-NOTICES.txt) and [reference notices](REFERENCE-NOTICES.txt) for upstream attribution.
