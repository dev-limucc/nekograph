package org.nekograph.feature.download;

import static org.telegram.messenger.LocaleController.getString;

import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.design.ListPage;
import org.nekograph.design.Press;
import org.nekograph.design.TextPrompt;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.NumberPicker;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.time.DayOfWeek;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** "Queue setting": everything about one queue. A change is saved at once. */
public final class QueueSettingsActivity extends ListPage implements Downloads.Listener {

    private static final int NAME = 0, SPACE_1 = 1, SCHEDULE = 2, DAYS = 3, START = 4, STOP = 5, START_WIFI = 6, STOP_WIFI = 7, PARALLEL = 8, SPACE_2 = 9, RESET = 10, FROM_MAIN = 11;

    private final DownloadQueue q;

    public QueueSettingsActivity(DownloadQueue q) {
        this.q = q;
    }

    @Override
    public boolean onFragmentCreate() {
        Downloads.get(currentAccount).addListener(this);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        Downloads.get(currentAccount).removeListener(this);
        super.onFragmentDestroy();
    }

    @Override
    public void onDownloadsChanged(boolean onlyProgress) {
        if (!onlyProgress && Downloads.queue(q.id) == null) removeSelfFromStack();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoDmQueueSetting);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Adapter();
    }

    @Override
    protected void onRow(View view, int row) {
        click(row);
    }

    private void changed() {
        Downloads.saveQueue(q);
        list.getAdapter().notifyItemRangeChanged(0, list.getAdapter().getItemCount());
    }

    @Override
    public void onResume() {
        super.onResume();
        // the user may come back from the system page for exact alarms
        if (q.scheduled) DownloadSchedule.arm(q);
    }

    private void click(int row) {
        switch (row) {
            case NAME:
                editName();
                break;
            case SCHEDULE:
                q.scheduled = !q.scheduled;
                changed();
                if (q.scheduled && !DownloadSchedule.isExact()) askExact();
                break;
            case DAYS:
                pickDays();
                break;
            case START:
            case STOP: {
                final int now = row == START ? q.startMinute : q.stopMinute;
                final TimePickerDialog dialog = new TimePickerDialog(getParentActivity(), Theme.isCurrentThemeDark() ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert,
                        (view, hour, minute) -> {
                            if (row == START) q.startMinute = hour * 60 + minute;
                            else q.stopMinute = hour * 60 + minute;
                            changed();
                        }, now / 60, now % 60, true);
                showDialog(dialog);
                break;
            }
            case PARALLEL:
                pickParallel();
                break;
            case RESET:
                confirm(R.string.NekoDmReset, () -> q.copySettings(new DownloadQueue(0, "", 0)));
                break;
            case FROM_MAIN:
                confirm(R.string.NekoDmFromMain, () -> q.copySettings(Downloads.queue(DownloadQueue.MAIN)));
                break;
        }
    }

    private void askExact() {
        try {
            getParentActivity().startActivity(new Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:" + getParentActivity().getPackageName())));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private void confirm(int title, Runnable action) {
        Ask.confirm(this, getString(title), getString(R.string.NekoDmSure), getString(R.string.OK), false, () -> {
            action.run();
            changed();
        });
    }

    private void editName() {
        TextPrompt.show(this, getString(R.string.NekoDmQueueName), q.title(), R.string.Change, TextPrompt.NAME, name -> {
            if (name.isEmpty()) return false;
            q.name = name;
            changed();
            return true;
        });
    }

    /** Saturday first, as in Telegraph. Our bits: Monday = 0 ... Sunday = 6. */
    private static final int[] WEEK = {5, 6, 0, 1, 2, 3, 4};

    private static String day(int bit) {
        final String name = DayOfWeek.of(bit + 1).getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault());
        return name.substring(0, 1).toUpperCase(Locale.getDefault()) + name.substring(1);
    }

    private void pickDays() {
        final Context context = getParentActivity();
        final int[] days = {q.days};
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        for (int bit : WEEK) {
            final CheckBoxCell cell = new CheckBoxCell(context, 1, resourceProvider);
            Press.row(cell, resourceProvider);
            cell.setText(day(bit), "", (days[0] & 1 << bit) != 0, true);
            cell.setOnClickListener(v -> {
                days[0] ^= 1 << bit;
                cell.setChecked((days[0] & 1 << bit) != 0, true);
            });
            box.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
        }
        sheet(box, null, R.string.Save, () -> q.days = days[0]);
    }

    private void pickParallel() {
        final NumberPicker wheel = new NumberPicker(getParentActivity(), resourceProvider);
        wheel.setMinValue(1);
        wheel.setMaxValue(DownloadQueue.MAX_PARALLEL);
        wheel.setValue(q.parallel);
        final LinearLayout box = new LinearLayout(getParentActivity());
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(wheel, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 20, 10, 20, 10));
        sheet(box, getString(R.string.NekoDmParallel), R.string.Change, () -> q.parallel = wheel.getValue());
    }

    private void sheet(LinearLayout box, CharSequence title, int button, Runnable save) {
        final BottomSheet sheet = new BottomSheet(getParentActivity(), false, resourceProvider);
        final ButtonWithCounterView ok = new ButtonWithCounterView(getParentActivity(), resourceProvider).setRound();
        ok.setText(getString(button), false);
        ok.setOnClickListener(v -> {
            save.run();
            changed();
            sheet.dismiss();
        });
        box.addView(ok, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48, 16, 8, 16, 8));
        if (title != null) sheet.setTitle(title);
        sheet.setApplyBottomPadding(false);
        sheet.setCustomView(box);
        showDialog(sheet);
    }

    private static String time(int minute) {
        return String.format(Locale.US, "%02d:%02d", minute / 60, minute % 60);
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {

        private static final int VALUE = 0, DETAIL = 1, CHECK = 2, SPACE = 3;

        @Override
        public int getItemCount() {
            return q.id == DownloadQueue.MAIN ? FROM_MAIN : FROM_MAIN + 1;
        }

        @Override
        public int getItemViewType(int row) {
            switch (row) {
                case NAME:
                case DAYS:
                    return DETAIL;
                case SCHEDULE:
                case START_WIFI:
                case STOP_WIFI:
                    return CHECK;
                case SPACE_1:
                case SPACE_2:
                    return SPACE;
                default:
                    return VALUE;
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() != SPACE && isRowEnabled(holder.getAdapterPosition());
        }

        private boolean isRowEnabled(int row) {
            return row != START_WIFI && row != STOP_WIFI && (row != NAME || q.id != DownloadQueue.MAIN);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            final Context context = parent.getContext();
            final View view;
            if (type == SPACE) {
                view = new ShadowSectionCell(context);
            } else if (type == DETAIL) {
                final TextDetailSettingsCell cell = new TextDetailSettingsCell(context);
                cell.setMultilineDetail(true);
                view = cell;
            } else {
                view = type == CHECK ? new TextCheckCell(context) : new TextSettingsCell(context);
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int row) {
            final View v = holder.itemView;
            switch (row) {
                case NAME:
                    ((TextDetailSettingsCell) v).setTextAndValue(getString(R.string.NekoDmQueueName), q.title(), false);
                    break;
                case DAYS: {
                    final List<String> days = new ArrayList<>();
                    for (int bit : WEEK) {
                        if ((q.days & 1 << bit) != 0) days.add(day(bit));
                    }
                    ((TextDetailSettingsCell) v).setTextAndValue(getString(R.string.NekoDmDays), TextUtils.join(", ", days), true);
                    break;
                }
                case SCHEDULE:
                    ((TextCheckCell) v).setTextAndCheck(getString(R.string.NekoDmSchedule), q.scheduled, true);
                    break;
                case START_WIFI:
                    ((TextCheckCell) v).setTextAndValueAndCheck(getString(R.string.NekoDmStartWifi), getString(R.string.NekoDmWifiInfo), false, true, true);
                    break;
                case STOP_WIFI:
                    ((TextCheckCell) v).setTextAndValueAndCheck(getString(R.string.NekoDmStopWifi), getString(R.string.NekoDmWifiInfo), false, true, true);
                    break;
                case START:
                    ((TextSettingsCell) v).setTextAndValue(getString(R.string.NekoDmStartTime), time(q.startMinute), true);
                    break;
                case STOP:
                    ((TextSettingsCell) v).setTextAndValue(getString(R.string.NekoDmStopTime), time(q.stopMinute), true);
                    break;
                case PARALLEL:
                    ((TextSettingsCell) v).setTextAndValue(getString(R.string.NekoDmParallel), String.valueOf(q.parallel), false);
                    break;
                case RESET:
                    ((TextSettingsCell) v).setText(getString(R.string.NekoDmReset), q.id != DownloadQueue.MAIN);
                    break;
                case FROM_MAIN:
                    ((TextSettingsCell) v).setText(getString(R.string.NekoDmFromMain), false);
                    break;
            }
            v.setAlpha(holder.getItemViewType() == SPACE || isRowEnabled(row) ? 1f : .5f);
        }
    }
}
