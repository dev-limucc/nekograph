package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.nekograph.core.StoredMessages;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.RequestDelegateTimestamp;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_aicompose;
import org.telegram.ui.Components.AiAlways;
import org.telegram.ui.Components.BulletinFactory;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Answers Telegram's own AI requests with Claude, so that its editor and summaries work as they are. */
public final class AiRequests {

    /** Shorter messages are read faster than their summary. */
    private static final int LONG_TEXT = 600;

    private static final class Job {
        volatile Claude.Call call;
        volatile boolean canceled;
    }

    private static final Map<Long, Job> jobs = new ConcurrentHashMap<>();

    private AiRequests() {
    }

    static boolean isOn() {
        return ClaudeKey.isSet() && AiSettings.official.on();
    }

    /** Whether Telegram's summary button stands on a message to which the server gave none. */
    public static boolean summarizes(MessageObject message) {
        return message.messageOwner.message != null && message.messageOwner.message.length() > LONG_TEXT && isOn() && message.getId() > 0 && !message.scheduled && !DialogObject.isEncryptedDialog(message.getDialogId());
    }

    /** true: the request is answered here and does not go to Telegram. */
    public static boolean answer(int account, int token, TLObject request, RequestDelegate done, RequestDelegateTimestamp doneAt) {
        final boolean compose = request instanceof TLRPC.TL_messages_composeMessageWithAI;
        if (!compose && !(request instanceof TLRPC.TL_messages_summarizeText) || !isOn()) return false;
        final long id = id(account, token);
        final Job job = new Job();
        jobs.put(id, job);
        final Consumer<TLObject> reply = result -> finish(id, job, result, null, done, doneAt);
        final Consumer<String> fail = error -> finish(id, job, null, error, done, doneAt);
        if (compose) compose(account, job, (TLRPC.TL_messages_composeMessageWithAI) request, reply, fail);
        else summarize(account, job, (TLRPC.TL_messages_summarizeText) request, reply, error -> {
            // Telegram's page says nothing when a summary fails
            BulletinFactory.global().createErrorBulletin(error).show();
            fail.accept(error);
        });
        return true;
    }

    public static void cancel(int account, int token) {
        final Job job = jobs.remove(id(account, token));
        if (job == null) return;
        job.canceled = true;
        if (job.call != null) job.call.cancel();
    }

    private static long id(int account, int token) {
        return (long) account << 32 | token & 0xFFFFFFFFL;
    }

    private static void finish(long id, Job job, TLObject result, String error, RequestDelegate done, RequestDelegateTimestamp doneAt) {
        Utilities.stageQueue.postRunnable(() -> {
            jobs.remove(id);
            if (job.canceled) return;
            TLRPC.TL_error e = null;
            if (error != null) {
                e = new TLRPC.TL_error();
                e.code = 400;
                e.text = error;
            }
            if (done != null) done.run(result, e);
            else if (doneAt != null) doneAt.run(result, e, System.currentTimeMillis());
        });
    }

    private static void start(Job job, String task, TLRPC.TL_textWithEntities text, Consumer<TLRPC.TL_textWithEntities> done, Consumer<String> failed) {
        if (job.canceled) return;
        job.call = AiWork.run(task, text, done, failed);
        if (job.canceled) job.call.cancel();
    }

    private static void compose(int account, Job job, TLRPC.TL_messages_composeMessageWithAI request, Consumer<TLObject> reply, Consumer<String> fail) {
        final TLRPC.TL_textWithEntities before = request.text;
        start(job, task(account, request), before, after -> Utilities.globalQueue.postRunnable(() -> {
            final TLRPC.TL_composedMessageWithAI result = new TLRPC.TL_composedMessageWithAI();
            result.result_text = after;
            result.diff_text = request.proofread ? AiDiff.of(before, after) : null;
            if (result.diff_text != null) result.flags |= TLObject.FLAG_0;
            reply.accept(result);
        }), fail);
    }

    private static String task(int account, TLRPC.TL_messages_composeMessageWithAI request) {
        final StringBuilder task = new StringBuilder();
        if (request.proofread) task.append("Correct the spelling, the grammar and the punctuation. Change nothing that is right; if all is right, give the text back as it is. ");
        final String style = style(account, request.tone);
        if (style != null) task.append("Rewrite the text in the style below. Keep what it says and who says it to whom. ");
        if (request.translate_to_lang != null) task.append("Translate the text to ").append(language(request.translate_to_lang)).append(". ");
        else task.append("Keep the language of the text, unless the style asks for another one. ");
        if (request.emojify) task.append("Add a few emoji where they fit. ");
        if (style != null) task.append("\n\n<style>").append(AiMarkup.escape(style)).append("</style>");
        return task.toString().trim();
    }

    /** null: no style is asked for. */
    private static String style(int account, TL_aicompose.InputAiComposeTone tone) {
        if (tone instanceof TL_aicompose.inputAiComposeToneSingleUse) return ((TL_aicompose.inputAiComposeToneSingleUse) tone).custom_prompt;
        final TL_aicompose.AiComposeTone known = AiAlways.findTone(account, tone);
        if (known instanceof TL_aicompose.TL_aiComposeTone) {
            final TL_aicompose.TL_aiComposeTone own = (TL_aicompose.TL_aiComposeTone) known;
            if (!TextUtils.isEmpty(own.prompt)) return own.prompt;
            // somebody else's style shows only its name and an example
            final TL_aicompose.aiComposeToneExample example = own.example_english;
            return own.title + (example == null || example.from == null || example.to == null ? "" : "\nExample before: " + example.from.text + "\nExample after: " + example.to.text);
        }
        if (tone instanceof TL_aicompose.inputAiComposeToneDefault) {
            final String name = ((TL_aicompose.inputAiComposeToneDefault) tone).tone;
            return TextUtils.isEmpty(name) ? null : name.equals("voice") ? "Clean written text made from speech: leave out filler words, false starts and repetitions, set the punctuation, change nothing else." : name;
        }
        return tone == null ? null : "clear and natural";
    }

    private static String language(String code) {
        return Locale.forLanguageTag(code.replace('_', '-')).getDisplayName(Locale.ENGLISH) + " (" + code + ")";
    }

    private static void summarize(int account, Job job, TLRPC.TL_messages_summarizeText request, Consumer<TLObject> reply, Consumer<String> fail) {
        final long dialog = DialogObject.getPeerDialogId(request.peer);
        final String language = request.to_lang == null ? AiSettings.languageRule("the text") : "Answer in " + language(request.to_lang) + ".";
        final String from = "SELECT data, mid, uid, date FROM %s WHERE uid = " + dialog + " AND mid = " + request.id;
        // those of a group with topics are in a table of their own
        StoredMessages.load(account, String.format(from, "messages_v2") + " UNION ALL " + String.format(from, "messages_topics"), 1, (m, row) -> true, found -> {
            if (found.isEmpty() || TextUtils.isEmpty(found.get(0).message)) {
                fail.accept(getString(R.string.NekoAiNoText));
                return;
            }
            final TLRPC.TL_textWithEntities text = AiMarkup.plain(found.get(0).message);
            text.entities = found.get(0).entities;
            start(job, AiTool.SUMMARIZE.task + " " + language, text, reply::accept, fail);
        });
    }
}
