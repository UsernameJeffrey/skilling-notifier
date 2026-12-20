# Skilling Notifier

![Skilling Notifier icon](icon.png)

Skilling Notifier is a RuneLite plugin for Old School RuneScape that sends Discord and Telegram notifications when Farming Guild contracts, farming patches and bird house runs are estimated to be ready. It supports herbs, trees, fruit trees, hardwood trees, seaweed and other farming activities, with optional advance reminders up to 120 minutes before completion.

## Features

- Track farming contracts, bird house runs and 16 farming patch types.
- Optional early reminders from 1 to 120 minutes before estimated readiness.
- Discord embeds with item thumbnails and optional personal @mentions; formatted Telegram messages.
- Notifications while logged out, as long as RuneLite remains open.
- Only the current or most recently played OSRS account is tracked. Delivery history is saved locally.

## Getting started

1. Enable RuneLite's built-in **Time Tracking** plugin and **Skilling Notifier**.
2. Under **Tracking**, enable the activities you want to monitor.
3. Visit your planted patches, Farming Guild contract crop or all four bird house locations so Time Tracking can record them.
4. Configure Discord and/or Telegram in **Notification settings** using the steps below.
5. Use **Show tracked timers** to check your account, crop locations and estimated completion times.

## Tracking

Enable each activity independently. Farming contracts are enabled by default; the other tracking options are opt-in.

- Farming contracts and bird houses.
- Herbs, trees, fruit trees and hardwood trees.
- Seaweed, cactus, calquat, crystal tree, celastrus and redwood.
- Hops, flowers, allotments, bushes, mushrooms and belladonna.

A farming run notification waits until all recorded, healthy planted patches of that type are estimated ready. It lists their locations and crop names. Trees and other crops requiring a health check are tracked until that check, not for repeated fruit or resource regrowth.

## Notification settings

Enable **Notify before ready** and set **Minutes before ready** (1–120) to get an additional reminder on each enabled channel. For example, with 10 minutes selected and a run due at 19:26, an early reminder is due at 19:16 and the regular notification at 19:26. If the run is already ready, only the regular notification is sent. Early reminders are disabled by default.

Discord and Telegram are independent and disabled by default. Existing channel settings are retained when upgrading.

### Discord setup

**1. Create a Discord Webhook**

1. Right-click the Discord channel you want notifications in.
2. Click **Edit Channel → Integrations → Webhooks → New Webhook**.
3. Give it a name (e.g. "Skilling Notifier") and click **Copy Webhook URL**.

Requires permission to manage webhooks. See the [Discord webhook guide](https://support.discord.com/hc/en-us/articles/228383668-Intro-to-Webhooks).

**2. Get Your Discord User ID (optional, for @mentions)**

1. In Discord, go to **Settings → Advanced** and enable **Developer Mode**.
2. Right-click your username anywhere → **Copy User ID**.

**3. Configure RuneLite**

Under **Notification settings**, paste the webhook into **Discord Webhook URL** and optionally the numeric ID into **Discord User ID (optional)**. Enable **Discord notifications** and tick **Send Discord test message**.

### Telegram setup

**1. Create a Telegram Bot**

1. Open [@BotFather](https://t.me/BotFather) and send `/newbot`.
2. Choose a display name and a unique bot username ending in `bot`.
3. Copy the bot token and open your new bot. Tap **Start** or send `/start`.

**2. Find your Chat ID**

For a private chat, your Chat ID is your numeric Telegram user ID. You can obtain it from [@userinfobot](https://t.me/userinfobot), a third-party bot. Never give it your bot token. Alternatively, use Telegram’s official [getUpdates API](https://core.telegram.org/bots/api#getupdates): after messaging your bot, open `https://api.telegram.org/bot<YOUR_BOT_TOKEN>/getUpdates` privately and find `message.chat.id`. For groups, add your bot and send `/start@YourBotUsername` in the group. Include any minus sign and keep the token private.

**3. Configure RuneLite**

Under **Notification settings**, enter **Telegram Bot Token** and **Telegram Chat ID**. Enable **Telegram notifications** and tick **Send Telegram test message**.

## Troubleshooting

- No notifications? Enable Time Tracking, select the activity and notification channel, and use **Show tracked timers** or send a test message.
- Discord test fails? Check your webhook URL. If a mention is missing, verify your numeric Discord User ID.
- Telegram test fails? Check your bot token and Chat ID, and make sure your bot can send messages.

## Important information

- RuneLite must stay open. Only the current or last-used standard OSRS account is tracked.
- Readiness times are estimates based on Time Tracking. Unobserved crop changes and network failures may cause missed, inaccurate or duplicate alerts.
- Notifications go directly to Discord or Telegram. Your OSRS display name, timer type, crop names and relevant patch locations are shared with the enabled service. Discord may receive your optional mention ID and load a public item thumbnail.
- The receiving service can see your IP address. Skilling Notifier does not collect it or send it in messages. No intermediary server, screenshots or gameplay automation are used.
- Keep your webhook URL, bot token and Chat ID private. RuneLite may sync these settings; masked fields are not encryption.

## Feedback and license

[Open an issue](https://github.com/UsernameJeffrey/skilling-notifier/issues) for bugs or suggestions. Never include your webhook, bot token or other private information.

[BSD 2-Clause License](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.txt) · [Reference notices](REFERENCE-NOTICES.txt)
