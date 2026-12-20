package com.skillingnotifier;

import java.util.Properties;
import java.util.regex.Pattern;
import okhttp3.HttpUrl;

final class NotificationCredentials
{
    private static final Pattern DISCORD_PATH = Pattern.compile("/api(?:/v[0-9]+)?/webhooks/[0-9]+/[A-Za-z0-9._-]+");
    private static final Pattern BOT_TOKEN = Pattern.compile("[0-9]+:[A-Za-z0-9_-]+");
    private static final Pattern CHAT = Pattern.compile("-?[0-9]+");
    final String webhook;
    final String botToken;
    final String chatId;

    NotificationCredentials(String webhook, String botToken, String chatId)
    {
        this.webhook = webhook.trim();
        this.botToken = botToken.trim();
        this.chatId = chatId.trim();
    }

    static NotificationCredentials from(Properties properties)
    {
        return new NotificationCredentials(properties.getProperty("discordWebhook", ""),
            properties.getProperty("telegramBotToken", ""), properties.getProperty("telegramChatId", ""));
    }

    Properties properties()
    {
        Properties properties = new Properties();
        properties.setProperty("discordWebhook", webhook);
        properties.setProperty("telegramBotToken", botToken);
        properties.setProperty("telegramChatId", chatId);
        return properties;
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

    String validate()
    {
        if (!webhook.isEmpty() && discordUrl() == null)
        {
            return "Enter a valid Discord HTTPS webhook URL from discord.com.";
        }
        if ((!botToken.isEmpty() || !chatId.isEmpty()) && telegramUrl() == null)
        {
            return "Enter a valid Telegram bot token and numeric chat ID, or leave both blank.";
        }
        return null;
    }
}
