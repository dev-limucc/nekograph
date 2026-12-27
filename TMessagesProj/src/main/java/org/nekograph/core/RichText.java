package org.nekograph.core;

import android.graphics.Paint;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.util.Base64;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.feature.send.Mention;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.tgnet.SerializedData;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.FormattedDateSpan;
import org.telegram.ui.Components.TextStyleSpan;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.utils.code.highlight.CodeHighlighting;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Between text as a message keeps it, plain with a list of styles, and text as a field shows it. */
public final class RichText {

    /** Code as it is typed, for a {@link java.util.regex.Pattern}: `code` or ```code```. In o`zbek the same key is an apostrophe. */
    public static final String TYPED_CODE = "```[\\s\\S]*?```|(?<![\\p{L}`])`[^`\\n]+`(?!\\p{L})";

    /** The styles that only change how words look, and the links, which every user of {@link #isFixed} looks for itself. */
    private static final Set<Class<?>> LOOKS = Set.of(TLRPC.TL_messageEntityBold.class, TLRPC.TL_messageEntityItalic.class, TLRPC.TL_messageEntityUnderline.class, TLRPC.TL_messageEntityStrike.class,
            TLRPC.TL_messageEntitySpoiler.class, TLRPC.TL_messageEntityBlockquote.class, TLRPC.TL_messageEntityTextUrl.class, TLRPC.TL_messageEntityUrl.class);

    public String text = "";
    public ArrayList<TLRPC.MessageEntity> entities = new ArrayList<>();

    public static RichText of(int account, CharSequence shown) {
        final RichText r = new RichText();
        final CharSequence[] result = {AndroidUtilities.getTrimmedString(shown)};
        final ArrayList<TLRPC.MessageEntity> found = MediaDataController.getInstance(account).getEntities(result, true);
        r.text = result[0].toString();
        if (found != null) r.entities = found;
        return r;
    }

    public static TLRPC.MessageEntity copy(TLRPC.MessageEntity style) {
        final SerializedData out = new SerializedData();
        style.serializeToStream(out);
        final SerializedData in = new SerializedData(out.toByteArray());
        final TLRPC.MessageEntity copy = TLRPC.MessageEntity.TLdeserialize(in, in.readInt32(false), false);
        out.cleanup();
        in.cleanup();
        if (copy instanceof TLRPC.TL_messageEntityCustomEmoji) ((TLRPC.TL_messageEntityCustomEmoji) copy).document = ((TLRPC.TL_messageEntityCustomEmoji) style).document;
        return copy;
    }

    /** Code, the name of a person or a date stands there: other letters would make it something else. */
    public static boolean isFixed(Spanned text, int start, int end) {
        for (Object style : text.getSpans(start, end, Object.class)) {
            if (style instanceof TLRPC.MessageEntity ? !LOOKS.contains(style.getClass()) : style instanceof TextStyleSpan ? ((TextStyleSpan) style).isMono()
                    : style instanceof URLSpanUserMention || style instanceof FormattedDateSpan || style instanceof CodeHighlighting.Span) return true;
        }
        return false;
    }

    public JSONObject save() throws JSONException {
        return new JSONObject().put("text", text).put("styles", styles());
    }

    private String styles() {
        final SerializedData data = new SerializedData();
        Vector.serialize(data, entities);
        final String styles = Base64.encodeToString(data.toByteArray(), Base64.NO_WRAP);
        data.cleanup();
        return styles;
    }

    public boolean isSame(RichText other) {
        return text.equals(other.text) && styles().equals(other.styles());
    }

    /** Where the words with a link under them lead. */
    public List<String> addresses() {
        final List<String> all = new ArrayList<>();
        for (TLRPC.MessageEntity style : entities) if (style instanceof TLRPC.TL_messageEntityTextUrl) all.add(style.url);
        return all;
    }

    public static RichText load(JSONObject saved) throws JSONException {
        final RichText r = new RichText();
        r.text = saved.getString("text");
        final SerializedData data = new SerializedData(Base64.decode(saved.getString("styles"), Base64.NO_WRAP));
        r.entities = Vector.deserialize(data, TLRPC.MessageEntity::TLdeserialize, false);
        data.cleanup();
        return r;
    }

    public static SpannableStringBuilder show(String text, ArrayList<TLRPC.MessageEntity> entities, Paint paint) {
        final SpannableStringBuilder shown = new SpannableStringBuilder(ChatActivityEnterView.applyMessageEntities(entities, text == null ? "" : text, paint.getFontMetricsInt()));
        Mention.keepKeys(shown, entities);
        return shown;
    }

    public SpannableStringBuilder show(Paint paint) {
        return show(text, entities, paint);
    }

    public static SpannableStringBuilder show(TLRPC.Message message) {
        return show(message.message, message.entities, Theme.chat_msgTextPaint);
    }
}
