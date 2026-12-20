package com.skillingnotifier;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.time.Instant;
import net.runelite.api.gameval.ItemID;
import java.io.IOException;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import org.junit.Test;
import static org.junit.Assert.*;
import static com.skillingnotifier.DeliveryLedger.Channel.*;

public class NotificationSenderTest
{
    private final NotificationCredentials credentials = new NotificationCredentials(
        "https://discord.com/api/webhooks/123456/dummy_token", "123456:dummy_token", "-123456");

    private NotificationSender sender(int code, String json)
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            assertEquals("POST", chain.request().method());
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(code).message("Mock").header("Retry-After", "90")
                .body(ResponseBody.create(MediaType.parse("application/json"), json)).build();
        }).build();
        return new NotificationSender(client, new Gson());
    }

    @Test
    public void credentialsRestrictDestinationsAndRejectUnsafeUrls()
    {
        assertNotNull(credentials.discordUrl());
        assertNotNull(credentials.telegramUrl());
        for (String url : new String[]{"http://discord.com/api/webhooks/1/t", "https://discord.com.evil.example/api/webhooks/1/t",
            "https://discord.com/api/webhooks/1/t?redirect=evil", "https://user@discord.com/api/webhooks/1/t",
            "https://discord.com:8443/api/webhooks/1/t", "https://discord.com/api/webhooks/1/t#evil", "https://discord.com/"})
        {
            assertNull(new NotificationCredentials(url, "", "").discordUrl());
        }
        assertNull(new NotificationCredentials("", "a/b:token", "abc").telegramUrl());
        assertNull(new NotificationCredentials("", "123:token", "").telegramUrl());
        assertEquals("api.telegram.org", credentials.telegramUrl().host());
    }

    @Test
    public void sendsValidDiscordPayloadWithoutMentionsOrSecrets()
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            String body = buffer.readUtf8();
            assertTrue(body.contains("allowed_mentions"));
            assertTrue(body.contains("Your notification channel is working."));
            assertTrue(body.contains("embeds"));
            assertFalse(body.contains("\"content\""));
            assertFalse(body.contains("dummy_token"));
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(204).message("Mock").body(ResponseBody.create(null, "")).build();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertTrue(notifier.send(DISCORD, credentials, SkillingNotification.test()).success);
    }

    @Test
    public void optionalMentionOnlyAllowsTheConfiguredUserForAllDiscordMessages()
    {
        String id = "123456789012345678";
        NotificationCredentials withMention = new NotificationCredentials(credentials.webhook,
            credentials.botToken, credentials.chatId, " " + id + " ");
        NotificationSender notifier = sender(204, "");
        SkillingNotification[] messages = {SkillingNotification.test(),
            SkillingNotification.contract("Player Name", "Lantadyme", ItemID.LANTADYME, false),
            SkillingNotification.herbs("Player Name", herbRun()), SkillingNotification.birdhouses("Player Name")};
        for (SkillingNotification message : messages)
        {
            JsonObject discord = notifier.payload(DISCORD, withMention, message);
            assertEquals("<@" + id + ">", discord.get("content").getAsString());
            JsonObject allowed = discord.getAsJsonObject("allowed_mentions");
            assertEquals(0, allowed.getAsJsonArray("parse").size());
            assertEquals(1, allowed.getAsJsonArray("users").size());
            assertEquals(id, allowed.getAsJsonArray("users").get(0).getAsString());
            assertFalse(allowed.has("roles"));
            assertEquals(notifier.payload(TELEGRAM, credentials, message),
                notifier.payload(TELEGRAM, withMention, message));
        }
    }

    @Test
    public void invalidMentionIdsNeverPreventNotificationsOrPingAnyone()
    {
        NotificationSender notifier = sender(204, "");
        for (String id : new String[]{null, "", " ", "123", "000000000000000000", "@everyone",
            "<@123456789012345678>", "123456789012345678 123456789012345679", "18446744073709551616"})
        {
            NotificationCredentials invalid = new NotificationCredentials(credentials.webhook, "", "", id);
            JsonObject discord = notifier.payload(DISCORD, invalid, SkillingNotification.test());
            assertFalse(discord.has("content"));
            assertFalse(discord.getAsJsonObject("allowed_mentions").has("users"));
            assertEquals(0, discord.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
            assertTrue(notifier.sendTest(DISCORD, invalid, true).success);
        }
    }

    @Test
    public void configuredMentionIsSentByDiscordTest()
    {
        String id = "123456789012345678";
        SkillingNotifierConfig config = new SkillingNotifierConfig()
        {
            @Override
            public String discordWebhook()
            {
                return credentials.webhook;
            }

            @Override
            public String discordUserId()
            {
                return id;
            }
        };
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            JsonObject json = new Gson().fromJson(buffer.readUtf8(), JsonObject.class);
            assertEquals("<@" + id + ">", json.get("content").getAsString());
            assertEquals(id, json.getAsJsonObject("allowed_mentions").getAsJsonArray("users").get(0).getAsString());
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(204).message("Mock").body(ResponseBody.create(null, "")).build();
        }).build();
        assertTrue(new NotificationSender(client, new Gson())
            .sendTest(DISCORD, NotificationCredentials.fromConfig(config), true).success);
    }

    @Test
    public void telegramRequiresConfirmedSuccess()
    {
        assertTrue(sender(200, "{\"ok\":true}").send(TELEGRAM, credentials, SkillingNotification.test()).success);
        assertFalse(sender(200, "{\"ok\":false}").send(TELEGRAM, credentials, SkillingNotification.test()).success);
        assertFalse(sender(200, "invalid response").send(TELEGRAM, credentials, SkillingNotification.test()).success);
    }

    @Test
    public void throttlingAndServerErrorsAreRetriedWithoutReportingSuccess()
    {
        NotificationSender.Result limited = sender(429, "{}").send(DISCORD, credentials, SkillingNotification.test());
        assertFalse(limited.success);
        assertEquals(90, limited.retrySeconds);
        assertFalse(sender(500, "{}").send(TELEGRAM, credentials, SkillingNotification.test()).success);
        assertEquals(300, sender(401, "{}").send(DISCORD, credentials, SkillingNotification.test()).retrySeconds);
    }

    @Test
    public void networkExceptionsDoNotExposeCredentialUrls()
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            throw new IOException("error with " + chain.request().url());
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        NotificationSender.Result result = notifier.send(DISCORD, credentials, SkillingNotification.test());
        assertFalse(result.success);
        assertFalse(result.status.contains("dummy_token"));
    }

    @Test
    public void missingCredentialsAndShutdownDoNotSend()
    {
        NotificationSender notifier = sender(204, "");
        assertFalse(notifier.send(DISCORD, new NotificationCredentials("", "", ""), SkillingNotification.test()).success);
        notifier.close();
        assertFalse(notifier.send(DISCORD, credentials, SkillingNotification.test()).success);
    }

    @Test
    public void readsNativeSettingsAndAcceptsBlankOrPartialCredentials()
    {
        SkillingNotifierConfig config = new SkillingNotifierConfig()
        {
            @Override
            public String discordWebhook()
            {
                return "  https://discord.com/api/webhooks/123456/dummy_token  ";
            }

            @Override
            public String telegramBotToken()
            {
                return "123456:dummy_token";
            }

            @Override
            public String telegramChatId()
            {
                return " -123456 ";
            }
        };
        NotificationCredentials read = NotificationCredentials.fromConfig(config);
        assertEquals(credentials.webhook, read.webhook);
        assertEquals(credentials.botToken, read.botToken);
        assertEquals(credentials.chatId, read.chatId);
        assertEquals("", config.discordUserId());
        assertFalse(config.discordNotifications());
        assertFalse(config.telegramNotifications());
        assertFalse(config.sendDiscordTest());
        assertFalse(config.sendTelegramTest());
        NotificationCredentials blank = new NotificationCredentials(null, null, null);
        assertNull(blank.discordUrl());
        assertNull(blank.telegramUrl());
        NotificationCredentials discordOnly = new NotificationCredentials(credentials.webhook, "invalid", "");
        assertNotNull(discordOnly.discordUrl());
        assertNull(discordOnly.telegramUrl());
    }

    @Test
    public void testMessagesOnlyUseTheSelectedEnabledService()
    {
        java.util.List<String> hosts = new java.util.ArrayList<>();
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            String host = chain.request().url().host();
            hosts.add(host);
            Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            String body = buffer.readUtf8();
            assertTrue(body.contains("Skilling Notifier: test notification."));
            assertFalse(body.contains("Farming Guild"));
            assertFalse(body.contains("Fossil Island"));
            boolean telegram = "api.telegram.org".equals(host);
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(telegram ? 200 : 204).message("Mock")
                .body(ResponseBody.create(MediaType.parse("application/json"), telegram ? "{\"ok\":true}" : "")).build();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertFalse(notifier.sendTest(DISCORD, credentials, false).success);
        assertFalse(notifier.sendTest(TELEGRAM, credentials, false).success);
        assertTrue(hosts.isEmpty());
        assertTrue(notifier.sendTest(DISCORD, credentials, true).success);
        assertEquals(java.util.Collections.singletonList("discord.com"), hosts);
        assertTrue(notifier.sendTest(TELEGRAM, credentials, true).success);
        assertEquals(java.util.Arrays.asList("discord.com", "api.telegram.org"), hosts);
        assertFalse(notifier.sendTest(TELEGRAM, new NotificationCredentials(credentials.webhook, "", ""), true).success);
        assertEquals(2, hosts.size());
    }


    private static FarmRunTimer.Run herbRun()
    {
        ContractCatalog catalog = new ContractCatalog();
        FarmRunTimer timer = new FarmRunTimer(catalog, new ContractTimer(catalog));
        return timer.run(patch -> {
            if (FarmRunTimer.PATCHES.get(0).equals(patch))
            {
                return "8:120000";
            }
            if (FarmRunTimer.PATCHES.get(1).equals(patch))
            {
                return "36:120000";
            }
            return null;
        }, 120000, null, null);
    }

    @Test
    public void obsoleteAccountCannotStartNotificationRequest()
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            fail("Obsolete account must not make a request");
            throw new AssertionError();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertFalse(notifier.send(DISCORD, credentials, SkillingNotification.herbs("Old account", herbRun()), () -> false).success);
        java.util.concurrent.atomic.AtomicInteger checks = new java.util.concurrent.atomic.AtomicInteger();
        // Profile changed after validation, but before starting the HTTP call.
        assertFalse(notifier.send(TELEGRAM, credentials, SkillingNotification.herbs("Old account", herbRun()), () -> checks.getAndIncrement() == 0).success);
    }

    @Test
    public void richNotificationsHaveExpectedFieldsAndNoPrivateProfileData()
    {
        NotificationSender notifier = sender(204, "");
        SkillingNotification[] notifications = {
            SkillingNotification.contract("Player Name", "Lantadyme", ItemID.LANTADYME, false),
            SkillingNotification.herbs("Player Name", herbRun()), SkillingNotification.birdhouses("Player Name")
        };
        String[] titles = {"🟢 Farming contract", "🌿 Herb Run", "🟠 Bird houses"};
        String[] descriptions = {"Farming contract ready to harvest\n\nCrop: Lantadyme", "Player Name your herbs are ready to harvest\n\nArdougne > Guam\nCatherby > Ranarr", "Bird houses are ready to check"};
        int[] colors = {0x2ECC71, 0x196F3D, 0xE67E22};
        String[] icons = {"Seed_pack.png", "Ranarr_weed.png", "Birdhouse.png"};
        for (int i = 0; i < notifications.length; i++)
        {
            JsonObject discord = notifier.payload(DISCORD, credentials, notifications[i]);
            assertFalse(discord.has("content"));
            assertEquals(0, discord.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
            JsonObject embed = discord.getAsJsonArray("embeds").get(0).getAsJsonObject();
            assertEquals(titles[i].substring(titles[i].indexOf(' ') + 1), embed.get("title").getAsString());
            if (i == 1)
            {
                assertFalse(embed.has("author"));
                assertEquals("\n" + descriptions[i], embed.get("description").getAsString());
            }
            else
            {
                assertEquals("Player Name", embed.getAsJsonObject("author").get("name").getAsString());
                assertEquals(descriptions[i], embed.get("description").getAsString());
            }
            assertEquals(colors[i], embed.get("color").getAsInt());
            assertEquals("attachment://" + icons[i],
                embed.getAsJsonObject("thumbnail").get("url").getAsString());
            assertEquals("Skilling Notifier", embed.getAsJsonObject("footer").get("text").getAsString());
            assertEquals(icons[i], discord.getAsJsonArray("attachments").get(0).getAsJsonObject().get("filename").getAsString());
            assertNotNull(getClass().getResource("/notification-icons/" + icons[i]));
            assertNotNull(Instant.parse(embed.get("timestamp").getAsString()));
            assertFalse(embed.has("image"));
            JsonObject telegram = notifier.payload(TELEGRAM, credentials, notifications[i]);
            assertEquals("HTML", telegram.get("parse_mode").getAsString());
            String expectedTelegram = "<b>" + titles[i] + "</b>" + (i == 0 ? "\n\n\n" : "\n\n")
                + (i == 1 ? "" : "Player Name ")
                + descriptions[i].replace(">", "&gt;").replace("\n\nCrop:", "\nCrop:") + "\n\nSkilling Notifier";
            assertEquals(expectedTelegram, telegram.get("text").getAsString());
            assertFalse(telegram.has("timestamp"));
        }
    }

    @Test
    public void discordSendsBundledPngInSameWebhookRequest()
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            assertEquals("discord.com", chain.request().url().host());
            assertTrue(chain.request().body().contentType().toString().startsWith("multipart/form-data"));
            Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            String body = buffer.readUtf8();
            assertTrue(body.contains("payload_json"));
            assertTrue(body.contains("files[0]"));
            assertTrue(body.contains("attachment://Seed_pack.png"));
            assertTrue(body.contains("image/png"));
            assertFalse(body.contains("dummy_token"));
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(204).message("Mock").body(ResponseBody.create(null, "")).build();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertTrue(notifier.send(DISCORD, credentials, SkillingNotification.contract("Player Name",
            "Lantadyme", ItemID.LANTADYME, false)).success);
    }

    @Test
    public void htmlEscapesNamesAndCropAndHealthChecksAreAccurate()
    {
        SkillingNotification message = SkillingNotification.contract("<A&B>", "A < B & C", ItemID.MAPLE_LOGS, true);
        assertTrue(message.telegramHtml().contains("&lt;A&amp;B&gt; Farming contract ready to check health"));
        assertTrue(message.telegramHtml().contains("Crop: A &lt; B &amp; C"));
        assertTrue(message.telegramHtml().contains("Farming contract ready to check health"));
        SkillingNotification herbs = SkillingNotification.herbs("<A&B>", herbRun());
        assertTrue(herbs.telegramHtml().contains("&lt;A&amp;B&gt; your herbs are ready to harvest"));
        assertTrue(herbs.telegramHtml().contains("Ardougne &gt; Guam"));
        assertFalse(herbs.telegramHtml().contains("10548"));
        assertFalse(herbs.telegramHtml().contains("Estimated readiness"));
    }
    @Test
    public void earlyNewFarmNotificationPostsValidJsonToBothChannels()
    {
        ContractCatalog catalog = new ContractCatalog();
        FarmRunTimer timer = new FarmRunTimer(catalog, new ContractTimer(catalog));
        String key = FarmRunTimer.patches(FarmType.SEAWEED).get(0);
        FarmRunTimer.Run run = timer.run(FarmType.SEAWEED, patch -> patch.equals(key) ? "4:120000" : null, 120000, null, null);
        SkillingNotification message = SkillingNotification.farm("Player Name", run).early(run.readyAt - 600, run.readyAt);
        NotificationCredentials withMention = new NotificationCredentials(credentials.webhook, credentials.botToken,
            credentials.chatId, "123456789012345678");
        java.util.List<String> hosts = new java.util.ArrayList<>();
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            String host = chain.request().url().host();
            hosts.add(host);
            assertTrue(chain.request().body().contentType().toString().startsWith("application/json"));
            Buffer buffer = new Buffer();
            chain.request().body().writeTo(buffer);
            JsonObject data = new Gson().fromJson(buffer.readUtf8(), JsonObject.class);
            boolean telegram = "api.telegram.org".equals(host);
            if (telegram)
            {
                assertEquals("HTML", data.get("parse_mode").getAsString());
                assertTrue(data.get("text").getAsString().contains("Estimated ready in 10 minutes"));
            }
            else
            {
                assertEquals("<@123456789012345678>", data.get("content").getAsString());
                assertFalse(data.has("attachments"));
                JsonObject embed = data.getAsJsonArray("embeds").get(0).getAsJsonObject();
                assertTrue(embed.get("description").getAsString().contains("Estimated ready in 10 minutes"));
            }
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(telegram ? 200 : 204).message("Mock")
                .body(ResponseBody.create(MediaType.parse("application/json"), telegram ? "{\"ok\":true}" : "")).build();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertTrue(notifier.send(DISCORD, withMention, message).success);
        assertTrue(notifier.send(TELEGRAM, withMention, message).success);
        assertEquals(java.util.Arrays.asList("discord.com", "api.telegram.org"), hosts);
    }
}
