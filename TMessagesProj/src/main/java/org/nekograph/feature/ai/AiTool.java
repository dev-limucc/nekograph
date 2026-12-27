package org.nekograph.feature.ai;

import org.telegram.messenger.R;

/** What can be done with one text. */
enum AiTool {
    SUMMARIZE(R.string.NekoAiSummarize, R.drawable.neko_ai_summarize, false, "Summarize the text in a few short sentences. Keep names, numbers and dates that matter."),
    KEY_POINTS(R.string.NekoAiKeyPoints, R.drawable.neko_ai_key_points, false, "List the key points of the text, one short line each, every line starting with \"• \"."),
    EXPLAIN(R.string.NekoAiExplain, R.drawable.neko_ai_explain, false, "Explain in simple words what the text means, also hard words, short forms and hints in it. Be brief."),
    REWRITE(R.string.NekoAiRewrite, R.drawable.neko_ai_rewrite, true, "Rewrite the text so that it reads clearer and smoother. Keep its meaning, its tone and about its length."),
    EMOJI(R.string.NekoAiEmoji, R.drawable.neko_ai_emoji, true, "Add a few emoji where they fit. Change nothing else.");

    final int title, icon;
    /** The result is the same text in another shape, so its language stays. */
    final boolean keepsLanguage;
    final String task;

    AiTool(int title, int icon, boolean keepsLanguage, String task) {
        this.title = title;
        this.icon = icon;
        this.keepsLanguage = keepsLanguage;
        this.task = task;
    }

    /** The task as one line for the model. */
    String order() {
        return keepsLanguage ? task + " Keep the language of the text." : task + " " + AiSettings.languageRule("the text");
    }
}
