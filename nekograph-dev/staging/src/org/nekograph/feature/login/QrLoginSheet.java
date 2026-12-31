package org.nekograph.feature.login;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.TelegramQRCodeWriter;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadialProgressView;

import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.util.HashMap;

/** Shows the login QR code. The code stays dark on white in every theme, otherwise cameras fail to read it. */
public class QrLoginSheet extends BottomSheet implements QrLoginSession.Listener {

    public interface Callback {
        void onAuthorized(TLGen_auth_Authorization_authorization authorization);
        void onPasswordNeeded();
    }

    private static final int QR_PIXELS = 768;

    private final QrLoginSession session;
    private final Callback callback;
    private final ImageView qrView;
    private final RadialProgressView progressView;
    private final TextView errorView;

    public QrLoginSheet(Context context, int account, Callback callback) {
        super(context, false);
        this.callback = callback;
        this.session = new QrLoginSession(account, this);
        fixNavigationBar();

        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(28), dp(24), dp(24));

        final TextView title = text(context, 22, Theme.key_dialogTextBlack);
        title.setTypeface(AndroidUtilities.bold());
        title.setText(getString(R.string.NekoQrLoginTitle));
        layout.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        final FrameLayout card = new FrameLayout(context);
        card.setBackground(Theme.createRoundRectDrawable(dp(28), Color.WHITE));
        qrView = new ImageView(context);
        qrView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        qrView.setContentDescription(getString(R.string.NekoQrLoginTitle));
        qrView.setAlpha(0f);
        card.addView(qrView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER, 20, 20, 20, 20));
        progressView = new RadialProgressView(context);
        progressView.setProgressColor(0xFF1F1F1F);
        progressView.setSize(dp(36));
        card.addView(progressView, LayoutHelper.createFrame(48, 48, Gravity.CENTER));
        layout.addView(card, LayoutHelper.createLinear(264, 264, Gravity.CENTER_HORIZONTAL, 0, 20, 0, 20));

        final TextView steps = text(context, 15, Theme.key_dialogTextGray2);
        steps.setLineSpacing(dp(4), 1f);
        steps.setText(getString(R.string.NekoQrLoginSteps));
        layout.addView(steps, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        errorView = text(context, 14, Theme.key_text_RedRegular);
        errorView.setVisibility(TextView.GONE);
        layout.addView(errorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 12, 0, 0));

        final ScrollView scroll = new ScrollView(context);
        scroll.addView(layout);
        setCustomView(scroll);
    }

    private TextView text(Context context, int size, int colorKey) {
        final TextView view = new TextView(context);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        ThemeBind.textColor(view, colorKey, resourcesProvider);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
        return view;
    }

    @Override
    public void show() {
        super.show();
        session.start();
    }

    @Override
    public void dismiss() {
        session.stop();
        super.dismiss();
    }

    @Override
    public void onLink(String link) {
        try {
            final HashMap<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 0);
            final TelegramQRCodeWriter writer = new TelegramQRCodeWriter();
            writer.includeSideQuads = true;
            final Bitmap bitmap = writer.encode(link, QR_PIXELS, QR_PIXELS, hints, null, 1f, Color.WHITE, 0xFF111111);
            qrView.setImageBitmap(bitmap);
            qrView.animate().alpha(1f).setDuration(200).start();
            progressView.animate().alpha(0f).setDuration(150).start();
            errorView.setVisibility(TextView.GONE);
        } catch (Exception e) {
            FileLog.e(e);
            onError(e.getClass().getSimpleName());
        }
    }

    @Override
    public void onAuthorized(TLGen_auth_Authorization_authorization authorization) {
        dismiss();
        callback.onAuthorized(authorization);
    }

    @Override
    public void onPasswordNeeded() {
        dismiss();
        callback.onPasswordNeeded();
    }

    @Override
    public void onError(String text) {
        errorView.setText(text);
        errorView.setVisibility(TextView.VISIBLE);
    }
}
