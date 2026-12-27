package org.nekograph.feature.ai;

import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

/** What stands in a bubble instead of its text. */
public final class AiText {

    final AiTool tool;
    /** null while Claude writes. */
    public TLRPC.TL_textWithEntities text;
    Claude.Call call;
    private boolean shown;

    AiText(AiTool tool) {
        this.tool = tool;
    }

    public int title() {
        return tool.title;
    }

    /** Whether the bubble has to be laid out again. */
    public boolean apply(MessageObject message) {
        // Telegram takes it away when the links of a stranger are shown
        if (shown && message.summarized) return false;
        shown = true;
        message.summarized = true;
        message.translated = false;
        message.caption = null;
        message.applyNewText(text.text);
        message.generateCaption();
        return true;
    }
}
