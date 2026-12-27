package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** The Messages API of Anthropic. Nothing that is sent, answered or failed is written to a log. */
public final class Claude {

    static String base = "https://api.anthropic.com";

    private static final int CONNECT_TIME = 15_000, READ_TIME = 120_000, STEP = 100;
    private static final ExecutorService threads = Executors.newCachedThreadPool();

    /** Called on the main thread, never after {@link Call#cancel}. */
    public interface Listener {
        default void text(String soFar) {
        }

        void done(Answer answer);

        /** refused: the same question will not be answered. */
        void failed(String error, boolean refused);
    }

    public static final class Answer {
        /** To be sent back as it is. */
        public final JSONArray content;
        public final String text;
        /** Why the answer ends early, 0 if it does not. */
        public final int note;
        /** The whole chat with this answer, in tokens. */
        public final int size;

        private Answer(JSONArray content, String text, int note, int size) {
            this.content = content;
            this.text = text;
            this.note = note;
            this.size = size;
        }
    }

    public static final class Call {
        private volatile boolean canceled;
        private volatile HttpURLConnection connection;

        public void cancel() {
            canceled = true;
            final HttpURLConnection c = connection;
            if (c != null) Utilities.globalQueue.postRunnable(c::disconnect);
        }

        private void post(Runnable r) {
            AndroidUtilities.runOnUIThread(() -> {
                if (!canceled) r.run();
            });
        }
    }

    /** An error with a text for the user. */
    private static final class Failure extends Exception {
        final boolean refused;

        Failure(String text, boolean refused) {
            super(text);
            this.refused = refused;
        }
    }

    private Claude() {
    }

    public static JSONArray text(String text) {
        try {
            return new JSONArray().put(new JSONObject().put("type", "text").put("text", text));
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    public static JSONObject turn(boolean user, JSONArray content) {
        try {
            return new JSONObject().put("role", user ? "user" : "assistant").put("content", content);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** chat: a longer answer with more thinking, and the start of the conversation is cached. */
    public static Call ask(String model, String system, JSONArray turns, boolean chat, Listener listener) {
        final String body;
        try {
            final JSONObject o = new JSONObject().put("model", model).put("max_tokens", chat ? 32000 : 16000).put("stream", true)
                    .put("system", system).put("messages", turns)
                    .put("output_config", new JSONObject().put("effort", chat ? "medium" : "low"));
            if (chat) o.put("cache_control", new JSONObject().put("type", "ephemeral"));
            if (!model.contains("haiku")) o.put("fallbacks", "default");
            body = o.toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
        return run(listener, call -> {
            final Answer answer = read(open(call, "/v1/messages", body), call, listener);
            call.post(() -> listener.done(answer));
        });
    }

    /** Asks for the list of models, which costs nothing. done gets null if the key works. */
    public static Call check(Consumer<String> done) {
        return run(new Listener() {
            @Override
            public void done(Answer answer) {
            }

            @Override
            public void failed(String error, boolean refused) {
                done.accept(error);
            }
        }, call -> {
            open(call, "/v1/models", null).getInputStream().close();
            call.post(() -> done.accept(null));
        });
    }

    private interface Work {
        void run(Call call) throws IOException, JSONException, Failure;
    }

    private static Call run(Listener listener, Work work) {
        final Call call = new Call();
        threads.execute(() -> {
            String error;
            boolean refused = false;
            try {
                work.run(call);
                return;
            } catch (Failure e) {
                error = e.getMessage();
                refused = e.refused;
            } catch (InterruptedIOException e) {
                error = getString(R.string.NekoAiTimeout);
            } catch (IOException e) {
                error = getString(R.string.NekoAiOffline);
            } catch (JSONException e) {
                error = getString(R.string.NekoAiBroken);
            } finally {
                if (call.connection != null) call.connection.disconnect();
            }
            final String text = error;
            final boolean no = refused;
            call.post(() -> listener.failed(text, no));
        });
        return call;
    }

    private static HttpURLConnection open(Call call, String path, String body) throws IOException, Failure {
        final String key = ClaudeKey.get();
        if (key == null) throw new Failure(getString(R.string.NekoAiNoKey), false);
        final HttpURLConnection c = (HttpURLConnection) new URL(base + path).openConnection();
        call.connection = c;
        c.setConnectTimeout(CONNECT_TIME);
        c.setReadTimeout(READ_TIME);
        c.setUseCaches(false);
        // a redirect would carry the key to another place
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("x-api-key", key);
        c.setRequestProperty("anthropic-version", "2026-10-21");
        c.setRequestProperty("anthropic-beta", "server-side-fallback-2026-07-01");
        // the usual one names the phone
        c.setRequestProperty("User-Agent", "android");
        if (call.canceled) throw new InterruptedIOException();
        if (body != null) {
            final byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            c.setDoOutput(true);
            c.setRequestProperty("content-type", "application/json");
            c.setFixedLengthStreamingMode(bytes.length);
            c.getOutputStream().write(bytes);
        }
        final int code = c.getResponseCode();
        if (code == 200) return c;
        JSONObject error = null;
        try (InputStream in = c.getErrorStream()) {
            if (in != null) error = new JSONObject(all(in)).optJSONObject("error");
        } catch (JSONException ignore) {
            // a page of something between us and the server
        }
        throw new Failure(explain(code, error == null ? new JSONObject() : error), false);
    }

    private static String all(InputStream in) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final byte[] part = new byte[4096];
        for (int n; (n = in.read(part)) > 0; ) out.write(part, 0, n);
        return out.toString("UTF-8");
    }

    /** code 0: the error came in the middle of an answer. */
    private static String explain(int code, JSONObject error) {
        final String type = error.optString("type"), message = error.optString("message");
        final JSONObject details = error.optJSONObject("details");
        if (code == 401 || type.equals("authentication_error")) return getString(R.string.NekoAiWrongKey);
        if (code == 402 || type.equals("billing_error") || message.contains("credit balance")) return getString(R.string.NekoAiNoCredit);
        if (details != null && details.optString("error_code").equals("enforced_spend_limit_reached")) return getString(R.string.NekoAiSpendLimit);
        if (code == 429 || type.equals("rate_limit_error")) return getString(R.string.NekoAiTooMany);
        if (code == 413 || type.equals("request_too_large") || message.contains("prompt is too long")) return getString(R.string.NekoAiTooLong);
        if (code == 504 || type.equals("timeout_error")) return getString(R.string.NekoAiTimeout);
        if (code >= 500 || type.equals("overloaded_error") || type.equals("api_error")) return getString(R.string.NekoAiOverloaded);
        if (message.contains("data retention")) return getString(R.string.NekoAiRetention);
        return formatString(R.string.NekoAiError, TextUtils.isEmpty(message) ? "HTTP " + code : message);
    }

    private static Answer read(HttpURLConnection connection, Call call, Listener listener) throws IOException, JSONException, Failure {
        final JSONArray blocks = new JSONArray();
        final StringBuilder text = new StringBuilder(), part = new StringBuilder();
        JSONObject block = null;
        String field = null, reason = "";
        int size = 0;
        long shown = 0;
        boolean whole = false;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            for (String line; !whole && (line = in.readLine()) != null; ) {
                if (!line.startsWith("data:")) continue;
                final JSONObject event = new JSONObject(line.substring(5));
                switch (event.optString("type")) {
                    case "message_start":
                        size = size(event.getJSONObject("message").optJSONObject("usage"), size);
                        break;
                    case "content_block_start":
                        block = event.getJSONObject("content_block");
                        field = block.optString("type");
                        part.setLength(0);
                        part.append(block.optString(field));
                        if (field.equals("text")) text.append(part);
                        break;
                    case "content_block_delta":
                        final JSONObject delta = event.getJSONObject("delta");
                        if (block == null) break;
                        switch (delta.optString("type")) {
                            case "text_delta":
                                part.append(delta.getString("text"));
                                text.append(delta.getString("text"));
                                break;
                            case "thinking_delta":
                                part.append(delta.getString("thinking"));
                                break;
                            case "signature_delta":
                                block.put("signature", block.optString("signature") + delta.getString("signature"));
                                break;
                        }
                        if (field.equals("text") && System.currentTimeMillis() - shown >= STEP) {
                            shown = System.currentTimeMillis();
                            final String soFar = text.toString();
                            call.post(() -> listener.text(soFar));
                        }
                        break;
                    case "content_block_stop":
                        if (block == null) break;
                        if (field.equals("text") || field.equals("thinking")) block.put(field, part.toString());
                        blocks.put(block);
                        block = null;
                        break;
                    case "message_delta":
                        reason = event.getJSONObject("delta").optString("stop_reason");
                        size = size(event.optJSONObject("usage"), size);
                        break;
                    case "message_stop":
                        whole = true;
                        break;
                    case "error":
                        throw new Failure(explain(0, event.getJSONObject("error")), false);
                }
            }
        }
        if (reason.equals("refusal")) throw new Failure(getString(R.string.NekoAiRefused), true);
        if (!whole) throw new IOException();
        final boolean full = reason.equals("model_context_window_exceeded");
        if (text.toString().trim().isEmpty()) throw new Failure(getString(full ? R.string.NekoAiTooLong : R.string.NekoAiEmpty), false);
        final int note = full ? R.string.NekoAiTooLong : reason.equals("end_turn") || reason.equals("stop_sequence") ? 0 : R.string.NekoAiCut;
        return new Answer(clean(blocks), text.toString(), note, size);
    }

    private static int size(JSONObject usage, int before) {
        if (usage == null) return before;
        return Math.max(before, usage.optInt("input_tokens") + usage.optInt("cache_creation_input_tokens") + usage.optInt("cache_read_input_tokens") + usage.optInt("output_tokens"));
    }

    /** The server takes its blocks back unchanged, but not the thoughts of a model that another one took over from, and no empty texts. */
    private static JSONArray clean(JSONArray blocks) throws JSONException {
        int taken = -1;
        for (int i = 0; i < blocks.length(); i++) if (blocks.getJSONObject(i).optString("type").equals("fallback")) taken = i;
        final JSONArray kept = new JSONArray();
        for (int i = 0; i < blocks.length(); i++) {
            final JSONObject block = blocks.getJSONObject(i);
            final String type = block.optString("type");
            if (type.equals("text") && block.optString("text").trim().isEmpty()) continue;
            if (type.equals("thinking") && block.optString("signature").isEmpty()) continue;
            if (i < taken && (type.equals("thinking") || type.equals("redacted_thinking") || type.equals("connector_text") || type.equals("tool_use"))) continue;
            kept.put(block);
        }
        return kept;
    }
}
