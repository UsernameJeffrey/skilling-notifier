# Skilling Notifier

![Skilling Notifier icon](icon.png)

Receive Discord and Telegram notifications from RuneLite when your Farming Guild contract, herb run or Fossil Island bird house run is estimated to be ready.

## Features

- **Farming contracts:** get a notification when the matching Farming Guild crop is estimated to be ready to harvest or check health.
- **Herb runs:** get one notification when all healthy planted herb patches recorded by Time Tracking are estimated to be ready.
- **Bird house runs:** get one notification when all tracked, seeded bird houses in a run are estimated to be ready.
- Notifications while logged out, if RuneLite remains open.
- Independent Discord and Telegram settings.
- Optional Discord @mention ping so you get a personal notification.
- Tracks only the current or most recently played OSRS account, with saved delivery history.

## Getting started

Install **Skilling Notifier** from the RuneLite Plugin Hub once approved.

1. Enable **Time Tracking**, the built-in RuneLite plugin.
2. Enable **Skilling Notifier** and open its settings.
3. For farming contracts, visit the Farming Guild with an active contract and the matching crop so Time Tracking can record it.
4. For bird house runs, visit all four Fossil Island bird house locations after setting up and seeding your houses.
5. For herb runs, visit and plant the herb patches you want to track.
6. Follow the Discord and/or Telegram setup below.
7. Enable the timer notifications you want under **Timers**.

## Discord setup

### 1. Create a Discord Webhook

1. In your Discord server, right-click the channel you want notifications in.
2. Click **Edit Channel → Integrations → Webhooks → New Webhook**.
3. Give it a name (e.g. "Skilling Notifier") and click **Copy Webhook URL**.

You need permission to manage webhooks. See the [Discord webhook guide](https://support.discord.com/hc/en-us/articles/228383668-Intro-to-Webhooks).

### 2. Get Your Discord User ID (optional, for @mentions)

1. In Discord, go to **Settings → Advanced** and enable **Developer Mode**.
2. Right-click your username anywhere → **Copy User ID**.

### 3. Configure Discord in RuneLite

1. Open the **Skilling Notifier** settings.
2. Open the **Discord** section and paste your webhook URL into **Webhook URL**.
3. Optional: paste your numeric User ID into **Discord User ID (optional)** for a personal @mention above each notification. Leave it blank for no ping.
4. Enable **Discord notifications**.
5. Tick **Send test message** to check that a message arrives in your Discord channel and mentions you if configured.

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
2. Open the **Telegram** section and enter your **Bot Token** and **Chat ID**.
3. Enable **Telegram notifications**.
4. Tick **Send test message** to confirm that your Telegram bot sends a message.

## Notification settings

| Setting | What it does |
| --- | --- |
| Notify when contract ready | Enable farming contract notifications. |
| Notify when herbs ready | Enable grouped herb run notifications. |
| Notify when bird houses ready | Enable grouped bird house run notifications. |
| Discord notifications | Send enabled alerts to your Discord webhook. |
| Telegram notifications | Send enabled alerts to your Telegram bot. |
| Webhook URL | Set your Discord webhook URL. |
| Discord User ID (optional) | Mention your Discord account in each Discord notification, including test messages. Leave blank for no ping. |
| Bot Token / Chat ID | Configure your Telegram bot and destination. Both fields are masked. |
| Send test message | Test only the selected, enabled notification service. |
| Show tracked timers | View the tracked account, herb patch locations, crop names and estimated completion times in local time. |

Discord and Telegram are both disabled by default. You can enable either service independently.

If upgrading from a version that used a separate credentials dialog, enter your credentials again. Previously stored local credentials are not copied into synchronized settings.

## Example notifications

Discord uses embeds with your OSRS username in the reminder (as author for contracts and bird houses, in the sentence for herb runs), a bundled PNG thumbnail (seed pack, Ranarr weed or birdhouse), a colored border and a timestamp. Discord titles have no emoji; Telegram retains emojis and uses bold headings, and the player name appears inline with the readiness message. Both use the following content (example player name):

```text
🟢 Farming contract


Example Player Farming contract ready to harvest
Crop: Lantadyme

Skilling Notifier
```

```text
🌿 Herb Run

Example Player your herbs are ready to harvest

Ardougne > Ranarr
Catherby > Lantadyme

Skilling Notifier
```

```text
🟠 Bird houses

Example Player Bird houses are ready to check

Skilling Notifier
```

Contracts that require checking health use a corresponding readiness message instead of harvest.

## Troubleshooting

- **No notifications?** Keep RuneLite open, enable Time Tracking and an alert/service, and use **Send test message** for the selected service.
- **Discord test fails?** Make sure the webhook still exists and the complete URL starts with `https://discord.com/api/`.
- **Discord @mention missing?** Copy your numeric User ID (not your username), check that you have access to the channel and check your Discord notification settings. Blank or invalid IDs send notifications without a ping.
- **Telegram test fails?** Check the bot token and numeric chat ID. Start a conversation with your own bot first, or check its permission to send messages in the target group.
- **Contract missing?** Visit the Farming Guild and check the matching crop in Time Tracking.
- **Herbs not tracked?** Visit your planted herb patches and confirm that Time Tracking has recorded them. Enable the herb run timer.
- **Bird houses not tracked?** Visit all four locations, check their Time Tracking status and seed your houses.
- Use **Show tracked timers** to check what the plugin has recorded.

## Important information

- **RuneLite must remain open.** After logout, the plugin continues tracking the last account used. When restarted, overdue saved timers for that account may trigger an alert if not already notified.
- Other saved accounts are ignored. Log in once with the plugin enabled to select your account; on first use, no account is selected until RuneLite identifies it. Switching accounts replaces the tracked account.
- Timers are estimates from Time Tracking. Crops may become diseased or die without a new observation. Confirm readiness in game.
- Herb runs use all recorded healthy planted standard herb patches, including the Farming Guild. Unknown, empty, diseased and dead patches are excluded. Visit your patches after planting to refresh the estimates. The plugin reads the saved RuneLite Time Tracking observations, growth stages and farming-tick offset for the selected account. It does not record an exact planting time independently. Show tracked timers lists each healthy recorded herb patch, its crop and estimated local completion time; the grouped alert waits for the latest recorded healthy patch and lists each included patch location and herb.
- All four bird house locations must be recorded, even if you seed fewer than four houses.
- Only standard OSRS profiles are supported, not Leagues or Deadman. Data is not updated live when logged out, away from a patch or playing on another device.
- A same-crop reassignment without an observation can be missed. Network failures can occasionally cause a duplicate alert.
- The plugin only sends notifications. It does not automate gameplay or perform any in-game actions.

## Privacy and security

- Alerts are sent directly over HTTPS to Discord (`discord.com`) or Telegram (`api.telegram.org`). No server operated by the plugin author or other intermediary is used. Both services are disabled by default; the plugin only contacts a service after you enable it.
- **Why does RuneLite show an IP address warning?** The receiving service can see the public IP address used for the connection, as with any normal internet request. Skilling Notifier does not actively collect your IP address or include it in notification messages. RuneLite requires a warning when a plugin communicates with external services.
- The enabled service receives your OSRS display name, timer type, readiness, contract crop (when relevant) and the herb patch locations and crops for herb-run reminders, plus the credentials needed for delivery. If configured, Discord also receives your Discord User ID for the @mention. Test messages contain no OSRS data.
- OSRS profile identifiers and patch counts are not sent. Discord notification thumbnails are bundled with the plugin and uploaded in the webhook request. No screenshots are sent.
- The webhook URL, Discord User ID, bot token and chat ID use standard RuneLite settings and may be synchronized when profile sync is enabled. Masked fields are not encryption. Do not share configuration exports or debug logs that may contain credentials.

## Feedback and issues

Found a bug or have an idea for another skilling notification? [Open an issue](https://github.com/UsernameJeffrey/skilling-notifier/issues). Please do not include your webhook URL, bot token or other private information.

## License

[BSD 2-Clause License](LICENSE). See [third-party notices](THIRD-PARTY-NOTICES.txt) and [reference notices](REFERENCE-NOTICES.txt) for upstream attribution.
