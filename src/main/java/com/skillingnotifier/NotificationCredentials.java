package com.skillingnotifier;

import java.util.regex.Pattern;
import okhttp3.HttpUrl;

final class NotificationCredentials
{
    private static final Pattern DISCORD_PATH = Pattern.compile("/api(?:/v[0-9]+)?/webhooks/[0-9]+/[A-Za-z0-9._-]+");
    private static final Pattern BOT_TOKEN = Pattern.compile("[0-9]+:[A-Za-z0-9_-]+");
    private static final Pattern CHAT = Pattern.compile("-?[0-9]+");
    private static final Pattern DISCORD_USER = Pattern.compile("[1-9][0-9]{16,19}");
    final String webhook;
    final String botToken;
    final String chatId;
    final String discordUserId;

    NotificationCredentials(String webhook, String botToken, String chatId)
    {
        this(webhook, botToken, chatId, "");
    }

    NotificationCredentials(String webhook, String botToken, String chatId, String discordUserId)
    {
        this.webhook = trim(webhook);
        this.discordUserId = trim(discordUserId);
        this.botToken = trim(botToken);
        this.chatId = trim(chatId);
    }

    private static String trim(String value)
    {
        return value == null ? "" : value.trim();
    }

    static NotificationCredentials fromConfig(SkillingNotifierConfig config)
    {
        return new NotificationCredentials(config.discordWebhook(), config.telegramBotToken(), config.telegramChatId(), config.discordUserId());
    }

    String discordMentionId()
    {
        if (!DISCORD_USER.matcher(discordUserId).matches())
        {
            return "";
        }
        try
        {
            Long.parseUnsignedLong(discordUserId);
            return discordUserId;
        }
        catch (NumberFormatException ignored)
        {
            return "";
        }
    }

    HttpUrl discordUrl()
    {
        HttpUrl url = HttpUrl.parse(webhook);
        if (url == null || !"https".equals(url.scheme()) || !"discord.com".equals(url.host())
            || url.port() != 443 || !url.username().isEmpty() || !url.password().isEmpty()
            || url.query() != null || url.fragment() != null
            || !DISCORD_PATH.matcher(url.encodedPath()).matches())
        {
            return null;
        }
        return url;
    }

    HttpUrl telegramUrl()
    {
        if (!BOT_TOKEN.matcher(botToken).matches() || !CHAT.matcher(chatId).matches())
        {
            return null;
        }
        return new HttpUrl.Builder().scheme("https").host("api.telegram.org")
            .addPathSegment("bot" + botToken).addPathSegment("sendMessage").build();
    }

}
