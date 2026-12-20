package com.skillingnotifier;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class NotificationSender
{
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final OkHttpClient client;
    private final Gson gson;
    private volatile Call activeCall;
    private volatile boolean closed;

    NotificationSender(OkHttpClient base, Gson gson)
    {
        this.client = base.newBuilder().followRedirects(false).followSslRedirects(false)
            .callTimeout(15, TimeUnit.SECONDS).connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS).build();
        this.gson = gson;
    }

    static final class Result
    {
        final boolean success;
        final String status;
        final long retrySeconds;

        Result(boolean success, String status, long retrySeconds)
        {
            this.success = success;
            this.status = status;
            this.retrySeconds = retrySeconds;
        }
    }

    JsonObject payload(DeliveryLedger.Channel channel, NotificationCredentials credentials, String message)
    {
        JsonObject body = new JsonObject();
        if (channel == DeliveryLedger.Channel.DISCORD)
        {
            body.addProperty("content", message);
            JsonObject mentions = new JsonObject();
            mentions.add("parse", new JsonArray());
            body.add("allowed_mentions", mentions);
        }
        else
        {
            body.addProperty("chat_id", credentials.chatId);
            body.addProperty("text", message);
        }
        return body;
    }

    Result sendTest(DeliveryLedger.Channel channel, NotificationCredentials credentials, boolean enabled)
    {
        if (!enabled)
        {
            return new Result(false, "Enable notifications for this service first", 0);
        }
        return send(channel, credentials, "Skilling Notifier: test notification. Your notification channel is working.");
    }

    Result send(DeliveryLedger.Channel channel, NotificationCredentials credentials, String message)
    {
        HttpUrl url = channel == DeliveryLedger.Channel.DISCORD ? credentials.discordUrl() : credentials.telegramUrl();
        if (url == null)
        {
            return new Result(false, "Missing or invalid credentials", 300);
        }
        if (closed)
        {
            return new Result(false, "Plugin stopped", 60);
        }
        Request request = new Request.Builder().url(url)
            .post(RequestBody.create(JSON, gson.toJson(payload(channel, credentials, message)))).build();
        Call call = client.newCall(request);
        activeCall = call;
        if (closed)
        {
            call.cancel();
        }
        try (Response response = call.execute())
        {
            int status = response.code();
            if (response.isSuccessful())
            {
                if (channel == DeliveryLedger.Channel.TELEGRAM)
                {
                    // Telegram reports delivery in its documented JSON envelope.
                    if (response.body() == null)
                    {
                        return new Result(false, "Telegram returned an empty response", 60);
                    }
                    JsonObject body = gson.fromJson(response.body().charStream(), JsonObject.class);
                    if (body == null || !body.has("ok") || !body.get("ok").getAsBoolean())
                    {
                        return new Result(false, "Telegram did not confirm delivery", 60);
                    }
                }
                return new Result(true, "Sent", 0);
            }
            long retry = status == 429 || status >= 500 ? 60 : 300;
            if (status == 429)
            {
                try
                {
                    retry = Math.max(retry, Math.min(3600, (long) Math.ceil(Double.parseDouble(response.header("Retry-After", "60")))));
                }
                catch (NumberFormatException ignored)
                {
                    // Use the safe default if Retry-After is not a number.
                }
            }
            return new Result(false, "HTTP " + status, retry);
        }
        catch (IOException | RuntimeException e)
        {
            // HTTP exception messages can contain the webhook URL or bot token.
            // Never log a request, response body or exception message.
            return new Result(false, "Network or response error", 60);
        }
        finally
        {
            activeCall = null;
        }
    }

    void close()
    {
        closed = true;
        Call call = activeCall;
        if (call != null)
        {
            call.cancel();
        }
    }
}
