package com.carlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;

public class AppsActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));

        GridView grid = new GridView(this);
        grid.setNumColumns(6);
        grid.setBackgroundColor(0xFF0B1020);
        grid.setPadding(20, 20, 20, 20);
        grid.setVerticalSpacing(16);

        grid.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return apps.size(); }
            @Override public Object getItem(int i) { return apps.get(i); }
            @Override public long getItemId(int i) { return i; }

            @Override
            public View getView(int i, View v, ViewGroup parent) {
                LinearLayout box;
                ImageView icon;
                TextView label;
                if (v == null) {
                    box = new LinearLayout(AppsActivity.this);
                    box.setOrientation(LinearLayout.VERTICAL);
                    box.setGravity(Gravity.CENTER_HORIZONTAL);
                    icon = new ImageView(AppsActivity.this);
                    icon.setLayoutParams(new LinearLayout.LayoutParams(96, 96));
                    label = new TextView(AppsActivity.this);
                    label.setTextColor(0xFFFFFFFF);
                    label.setTextSize(14);
                    label.setSingleLine(true);
                    label.setGravity(Gravity.CENTER);
                    box.addView(icon);
                    box.addView(label);
                    box.setTag(new View[]{icon, label});
                } else {
                    box = (LinearLayout) v;
                }
                View[] parts = (View[]) box.getTag();
                ResolveInfo ri = apps.get(i);
                ((ImageView) parts[0]).setImageDrawable(ri.loadIcon(pm));
                ((TextView) parts[1]).setText(ri.loadLabel(pm));
                return box;
            }
        });

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int pos, long id) {
                ResolveInfo ri = apps.get(pos);
                Intent l = new Intent(Intent.ACTION_MAIN);
                l.addCategory(Intent.CATEGORY_LAUNCHER);
                l.setClassName(ri.activityInfo.packageName, ri.activityInfo.name);
                l.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(l);
                } catch (Exception ignored) {
                }
            }
        });

        setContentView(grid);
    }
}
