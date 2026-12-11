package com.mistyle.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    static final int MIUI_ORANGE = 0xFFFF6900;
    private static final int COLS = 4;
    private static final int ROWS = 5;

    private LauncherApps launcherApps;
    private PagesView pages;
    private LinearLayout dotsRow;
    private int dotSizePx;

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        launcherApps = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
        float density = getResources().getDisplayMetrics().density;
        dotSizePx = (int) (7 * density);
        buildUi();
        loadApps();

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_PACKAGE_ADDED);
        filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        filter.addDataScheme("package");
        registerReceiver(packageReceiver, filter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(packageReceiver);
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content.addView(buildSearchPill(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        pages = new PagesView(this);
        pages.setListener(new PagesView.Listener() {
            @Override
            public void onPageSelected(int index, int count) {
                updateDots(index, count);
            }
        });
        content.addView(pages, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        dotsRow = new LinearLayout(this);
        dotsRow.setOrientation(LinearLayout.HORIZONTAL);
        dotsRow.setGravity(Gravity.CENTER);
        int pad = (int) (14 * getResources().getDisplayMetrics().density);
        dotsRow.setPadding(0, pad, 0, pad);
        content.addView(dotsRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
    }

    private View buildSearchPill() {
        float density = getResources().getDisplayMetrics().density;
        int side = (int) (18 * density);

        LinearLayout pill = new LinearLayout(this);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(side, side, side, side);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.HORIZONTAL);
        inner.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0x88000000);
        bg.setCornerRadius(26 * density);
        inner.setBackground(bg);
        inner.setPadding((int) (20 * density), (int) (10 * density),
                (int) (20 * density), (int) (10 * density));

        TextView g = new TextView(this);
        g.setText("G");
        g.setTextColor(Color.WHITE);
        g.setTypeface(Typeface.DEFAULT_BOLD);
        g.setTextSize(16);
        g.setPadding(0, 0, (int) (10 * density), 0);
        inner.addView(g);

        TextView hint = new TextView(this);
        hint.setText("Поиск в Google");
        hint.setTextColor(0xCCFFFFFF);
        hint.setTextSize(14);
        inner.addView(hint);

        pill.addView(inner);
        pill.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent google = getPackageManager().getLaunchIntentForPackage(
                        "com.google.android.googlequicksearchbox");
                if (google != null) {
                    google.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(google);
                } else {
                    Toast.makeText(MainActivity.this,
                            "Приложение Google не установлено", Toast.LENGTH_SHORT).show();
                }
            }
        });
        return pill;
    }

    private void loadApps() {
        List<LauncherActivityInfo> infos =
                launcherApps.getActivityList(null, Process.myUserHandle());
        final Collator collator = Collator.getInstance(Locale.getDefault());
        Collections.sort(infos, new Comparator<LauncherActivityInfo>() {
            @Override
            public int compare(LauncherActivityInfo a, LauncherActivityInfo b) {
                String la = a.getLabel() == null ? "" : a.getLabel().toString();
                String lb = b.getLabel() == null ? "" : b.getLabel().toString();
                return collator.compare(la, lb);
            }
        });

        List<View> pageViews = new ArrayList<>();
        List<LauncherActivityInfo> current = new ArrayList<>();
        for (LauncherActivityInfo info : infos) {
            current.add(info);
            if (current.size() == COLS * ROWS) {
                pageViews.add(buildPage(current));
                current = new ArrayList<>();
            }
        }
        if (!current.isEmpty()) {
            pageViews.add(buildPage(current));
        }
        pages.setPages(pageViews);
        updateDots(0, pageViews.size());
    }

    private View buildPage(List<LauncherActivityInfo> apps) {
        float density = getResources().getDisplayMetrics().density;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        int index = 0;
        for (int row = 0; row < ROWS; row++) {
            LinearLayout rowView = new LinearLayout(this);
            rowView.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < COLS; col++) {
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams cellParams = new LinearLayout.LayoutParams(
                        0, (int) (88 * density), 1f);
                cell.setLayoutParams(cellParams);
                if (index < apps.size()) {
                    final LauncherActivityInfo info = apps.get(index++);
                    ImageView icon = new ImageView(this);
                    try {
                        icon.setImageDrawable(info.getBadgedIcon(0));
                    } catch (Exception e) {
                        icon.setImageResource(android.R.drawable.sym_def_app_icon);
                    }
                    icon.setAdjustViewBounds(true);
                    int iconSize = (int) (52 * density);
                    icon.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));

                    TextView label = new TextView(this);
                    label.setText(info.getLabel());
                    label.setTextColor(Color.WHITE);
                    label.setTextSize(11);
                    label.setMaxLines(1);
                    label.setShadowLayer(4, 0, 2, 0xAA000000);
                    LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    labelParams.topMargin = (int) (6 * density);
                    label.setLayoutParams(labelParams);

                    cell.addView(icon);
                    cell.addView(label);
                    cell.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            launchApp(info);
                        }
                    });
                    cell.setOnLongClickListener(new View.OnLongClickListener() {
                        @Override
                        public boolean onLongClick(View v) {
                            showAppMenu(info);
                            return true;
                        }
                    });
                }
                rowView.addView(cell);
            }
            page.addView(rowView, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        }
        return page;
    }

    private void launchApp(LauncherActivityInfo info) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setClassName(info.getComponentName().getPackageName(),
                    info.getComponentName().getClassName());
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось запустить приложение", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppMenu(final LauncherActivityInfo info) {
        final String title = info.getLabel() == null ? "" : info.getLabel().toString();
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setItems(new CharSequence[]{"О приложении", "Отмена"},
                        new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                if (which == 0) {
                                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package",
                                                    info.getComponentName().getPackageName(), null));
                                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(i);
                                }
                            }
                        })
                .show();
    }

    private void updateDots(int current, int count) {
        dotsRow.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.OVAL);
            bg.setColor(i == current ? MIUI_ORANGE : 0x66FFFFFF);
            dot.setBackground(bg);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dotSizePx, dotSizePx);
            p.leftMargin = dotSizePx / 2;
            p.rightMargin = dotSizePx / 2;
            dotsRow.addView(dot, p);
        }
    }
}
