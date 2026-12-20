package com.skillingnotifier;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class NotificationSender
{
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private final OkHttpClient client;
    private final Gson gson;
    private volatile ActiveRequest activeRequest;
    private volatile boolean closed;

    NotificationSender(OkHttpClient base, Gson gson)
    {
        this.client = base.newBuilder().followRedirects(false).followSslRedirects(false)
            .callTimeout(15, TimeUnit.SECONDS).connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS).build();
        this.gson = gson;
    }

    private static final class ActiveRequest
    {
        final Call call;
        final BooleanSupplier permitted;

        ActiveRequest(Call call, BooleanSupplier permitted)
        {
            this.call = call;
            this.permitted = permitted;
        }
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

    JsonObject payload(DeliveryLedger.Channel channel, NotificationCredentials credentials, SkillingNotification message)
    {
        JsonObject body = new JsonObject();
        if (channel == DeliveryLedger.Channel.DISCORD)
        {
            JsonArray embeds = new JsonArray();
            embeds.add(message.discordEmbed(Instant.now()));
            body.add("embeds", embeds);
            JsonObject mentions = new JsonObject();
            mentions.add("parse", new JsonArray());
            String userId = credentials.discordMentionId();
            if (!userId.isEmpty())
            {
                body.addProperty("content", "<@" + userId + ">");
                JsonArray users = new JsonArray();
                users.add(userId);
                mentions.add("users", users);
            }
            body.add("allowed_mentions", mentions);
            if (message.icon != null)
            {
                JsonObject attachment = new JsonObject();
                attachment.addProperty("id", 0);
                attachment.addProperty("filename", message.icon);
                JsonArray attachments = new JsonArray();
                attachments.add(attachment);
                body.add("attachments", attachments);
            }
        }
        else
        {
            body.addProperty("chat_id", credentials.chatId);
            body.addProperty("text", message.telegramHtml());
            body.addProperty("parse_mode", "HTML");
        }
        return body;
    }

    Result sendTest(DeliveryLedger.Channel channel, NotificationCredentials credentials, boolean enabled)
    {
        if (!enabled)
        {
            return new Result(false, "Enable notifications for this service first", 0);
        }
        return send(channel, credentials, SkillingNotification.test());
    }

    Result send(DeliveryLedger.Channel channel, NotificationCredentials credentials, SkillingNotification message)
    {
        return send(channel, credentials, message, () -> true);
    }

    Result send(DeliveryLedger.Channel channel, NotificationCredentials credentials, SkillingNotification message, BooleanSupplier permitted)
    {
        if (!permitted.getAsBoolean())
        {
            return new Result(false, "Tracked account changed", 0);
        }
        HttpUrl url = channel == DeliveryLedger.Channel.DISCORD ? credentials.discordUrl() : credentials.telegramUrl();
        if (url == null)
        {
            return new Result(false, "Missing or invalid credentials", 300);
        }
        if (closed)
        {
            return new Result(false, "Plugin stopped", 60);
        }
        String json = gson.toJson(payload(channel, credentials, message));
        RequestBody requestBody = RequestBody.create(JSON, json);
        if (channel == DeliveryLedger.Channel.DISCORD && message.icon != null)
        {
            // Send the bundled PNG with the webhook itself: no separate image service request.
            try (InputStream icon = NotificationSender.class.getResourceAsStream("/notification-icons/" + message.icon))
            {
                if (icon == null)
                {
                    return new Result(false, "Notification icon missing", 300);
                }
                requestBody = new MultipartBody.Builder().setType(MultipartBody.FORM)
                    .addFormDataPart("payload_json", json)
                    .addFormDataPart("files[0]", message.icon, RequestBody.create(MediaType.parse("image/png"), icon.readAllBytes()))
                    .build();
            }
            catch (IOException e)
            {
                return new Result(false, "Could not read notification icon", 300);
            }
        }
        Request request = new Request.Builder().url(url).post(requestBody).build();
        Call call = client.newCall(request);
        activeRequest = new ActiveRequest(call, permitted);
        if (closed || !permitted.getAsBoolean())
        {
            call.cancel();
            activeRequest = null;
            return new Result(false, "Plugin stopped or tracked account changed", 0);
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
            activeRequest = null;
        }
    }

    void cancelObsoleteRequest()
    {
        ActiveRequest request = activeRequest;
        if (request != null && !request.permitted.getAsBoolean())
        {
            request.call.cancel();
        }
    }

    void close()
    {
        closed = true;
        ActiveRequest request = activeRequest;
        if (request != null)
        {
            request.call.cancel();
        }
    }
}
