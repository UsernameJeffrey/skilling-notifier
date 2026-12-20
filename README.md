# Skilling Notifier

![Skilling Notifier icon](icon.png)

Get Discord and Telegram notifications from RuneLite when farming patches, Farming Guild contracts or bird houses are estimated to be ready.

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

A farming run notification waits until all recorded, healthy planted patches of that type are estimated ready. It lists their locations and crop names. Trees and other crops requiring a health check are tracked until that check, not for repeated fruit or resource regrowth. The farming table includes the standard patch locations supported by the pinned RuneLite Time Tracking version.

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

## Example notification

```text
🌿 Herb Run (early reminder)

Example Player your herbs will be ready to harvest

Ardougne > Ranarr
Catherby > Lantadyme

Estimated ready in 10 minutes

Skilling Notifier
```

Discord uses an embed with a thumbnail, colored border and timestamp; Telegram uses bold headings and its own timestamp. The normal readiness message follows separately. No screenshots are sent.

## Troubleshooting

- No alerts? Keep RuneLite and Time Tracking enabled, enable the activity and notification channel, and send a test message.
- Missing patches or contract? Visit them in game and check **Show tracked timers**. Unknown, empty, diseased and dead patches are excluded.
- Bird houses missing? Visit all four Fossil Island locations after planting; all four locations must be recorded, even if you seed fewer than four houses.
- Discord test fails? Check the webhook still exists and starts with `https://discord.com/api/`. For a ping, enter a numeric Discord User ID and check channel notification settings.
- Telegram test fails? Check the token and numeric chat ID, and make sure you started your bot or gave it permission to send group messages.

## Important information and privacy

- RuneLite must stay open. After logout, the plugin uses saved observations for the last account. Other profiles and non-standard modes (Leagues/Deadman) are ignored. Data is not updated live away from a patch or on another device.
- All readiness times are estimates using RuneLite's recorded crop stages and farming-tick offset. Disease or crop changes can invalidate estimates. Confirm readiness in game. Unobserved same-crop replants or assignments can be missed; ambiguous network failures can cause a duplicate.
- Notifications are sent directly over HTTPS to Discord or Telegram using your configured credentials; there is no plugin-author server. The enabled service receives your OSRS display name, timer type, crop names and relevant farming patch locations. Discord may receive your optional mention ID and load a public RuneLite item thumbnail. Test messages contain no OSRS data.
- The receiving service can see your public IP as with any internet request. The plugin does not collect or include your IP address in messages; RuneLite requires a warning for external communication.
- Keep webhook URLs, bot tokens and chat IDs private. Standard RuneLite settings may sync when profile sync is enabled; masked fields are not encryption. Do not share config exports or debug logs containing credentials.
- The plugin only sends notifications and does not automate gameplay or perform in-game actions.

## Feedback and license

[Open an issue](https://github.com/UsernameJeffrey/skilling-notifier/issues) for bugs or suggestions. Never include your webhook, bot token or other private information.

[BSD 2-Clause License](LICENSE) · [Third-party notices](THIRD-PARTY-NOTICES.txt) · [Reference notices](REFERENCE-NOTICES.txt)
