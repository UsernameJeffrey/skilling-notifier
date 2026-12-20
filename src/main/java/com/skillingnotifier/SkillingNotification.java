package com.skillingnotifier;

import com.google.gson.JsonObject;
import java.time.Instant;
import net.runelite.api.gameval.ItemID;

/** A channel-independent notification with no account identifiers other than the display name. */
final class SkillingNotification
{
    private static final String NAME = "Skilling Notifier";
    private static final String ICON_BASE = "https://static.runelite.net/cache/item/icon/";
    final String heading;
    final String player;
    final String message;
    final String crop;
    final int color;
    final String icon;

    private SkillingNotification(String heading, String player, String message, String crop, int color, String icon)
    {
        this.heading = heading;
        this.player = player;
        this.message = message;
        this.crop = crop;
        this.color = color;
        this.icon = icon;
    }

    static SkillingNotification contract(String player, String crop, int item, boolean checkHealth)
    {
        return new SkillingNotification("🟢 Farming contract", player,
            checkHealth ? "Farming contract ready to check health" : "Farming contract ready to harvest",
            crop, 0x2ECC71, "Seed_pack.png");
    }

    static SkillingNotification herbs(String player, HerbRunTimer.Run run)
    {
        String patches = run.notificationPatches();
        String message = player + " your herbs are ready to harvest"
            + (patches.isEmpty() ? "" : "\n\n" + patches);
        // Herb runs show the player in the sentence rather than as an embed author.
        return new SkillingNotification("🌿 Herb Run", null, message, null,
            0x196F3D, "Ranarr_weed.png");
    }

    static SkillingNotification birdhouses(String player)
    {
        return new SkillingNotification("🟠 Bird houses", player, "Bird houses are ready to check", null,
            0xE67E22, "Birdhouse.png");
    }

    static SkillingNotification test()
    {
        return new SkillingNotification("Skilling Notifier test", null,
            "Skilling Notifier: test notification. Your notification channel is working.", null, 0x2ECC71, null);
    }

    JsonObject discordEmbed(Instant timestamp)
    {
        JsonObject embed = new JsonObject();
        embed.addProperty("title", icon == null ? heading : heading.substring(heading.indexOf(' ') + 1));
        if (player != null)
        {
            JsonObject author = new JsonObject();
            author.addProperty("name", player);
            embed.add("author", author);
        }
        embed.addProperty("description", ("Ranarr_weed.png".equals(icon) ? "\n" : "")
            + message + (crop == null ? "" : "\n\nCrop: " + crop));
        embed.addProperty("color", color);
        JsonObject thumbnail = new JsonObject();
        thumbnail.addProperty("url", icon == null ? ICON_BASE + ItemID.DIBBER + ".png" : "attachment://" + icon);
        embed.add("thumbnail", thumbnail);
        JsonObject footer = new JsonObject();
        footer.addProperty("text", NAME);
        embed.add("footer", footer);
        embed.addProperty("timestamp", timestamp.toString());
        return embed;
    }

    String telegramHtml()
    {
        return "<b>" + html(heading) + "</b>" + (crop == null ? "\n\n" : "\n\n\n")
            + (player == null ? "" : html(player) + " ")
            + html(message) + (crop == null ? "" : "\nCrop: " + html(crop)) + "\n\n" + NAME;
    }

    private static String html(String value)
    {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
