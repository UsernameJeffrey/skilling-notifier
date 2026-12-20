package com.skillingnotifier;

import com.google.gson.Gson;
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
        assertNull(credentials.validate());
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
            assertTrue(body.contains("test message"));
            assertFalse(body.contains("dummy_token"));
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                .code(204).message("Mock").body(ResponseBody.create(null, "")).build();
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        assertTrue(notifier.send(DISCORD, credentials, "test message").success);
    }

    @Test
    public void telegramRequiresConfirmedSuccess()
    {
        assertTrue(sender(200, "{\"ok\":true}").send(TELEGRAM, credentials, "test").success);
        assertFalse(sender(200, "{\"ok\":false}").send(TELEGRAM, credentials, "test").success);
        assertFalse(sender(200, "invalid response").send(TELEGRAM, credentials, "test").success);
    }

    @Test
    public void throttlingAndServerErrorsAreRetriedWithoutReportingSuccess()
    {
        NotificationSender.Result limited = sender(429, "{}").send(DISCORD, credentials, "test");
        assertFalse(limited.success);
        assertEquals(90, limited.retrySeconds);
        assertFalse(sender(500, "{}").send(TELEGRAM, credentials, "test").success);
        assertEquals(300, sender(401, "{}").send(DISCORD, credentials, "test").retrySeconds);
    }

    @Test
    public void networkExceptionsDoNotExposeCredentialUrls()
    {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(chain -> {
            throw new IOException("error with " + chain.request().url());
        }).build();
        NotificationSender notifier = new NotificationSender(client, new Gson());
        NotificationSender.Result result = notifier.send(DISCORD, credentials, "test");
        assertFalse(result.success);
        assertFalse(result.status.contains("dummy_token"));
    }

    @Test
    public void missingCredentialsAndShutdownDoNotSend()
    {
        NotificationSender notifier = sender(204, "");
        assertFalse(notifier.send(DISCORD, new NotificationCredentials("", "", ""), "test").success);
        notifier.close();
        assertFalse(notifier.send(DISCORD, credentials, "test").success);
    }
}
