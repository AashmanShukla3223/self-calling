package com.parallax.selfcalling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Toast;

import com.parallax.selfcalling.audio.CallRecorder;
import com.parallax.selfcalling.databinding.ActivityCallRecordingsBinding;
import com.parallax.selfcalling.databinding.ItemCallBinding;
import com.parallax.selfcalling.util.CallEntry;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Lists auto-recorded calls (files written by {@link CallRecorder}). */
public class CallRecordingsActivity extends Activity {

    private ActivityCallRecordingsBinding b;
    private List<File> items = new ArrayList<>();
    private final SimpleDateFormat fmt =
            new SimpleDateFormat("EEE, MMM d · HH:mm:ss", Locale.getDefault());

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int position) { return items.get(position); }
        @Override public long getItemId(int position) { return items.get(position).lastModified(); }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            ItemCallBinding row;
            if (convertView == null) {
                row = ItemCallBinding.inflate(getLayoutInflater(), parent, false);
            } else {
                row = (ItemCallBinding) convertView.getTag();
            }
            File f = items.get(position);
            row.rowIcon.setImageResource(R.drawable.ic_mic);
            row.rowTitle.setText(f.getName());
            row.rowSub.setText(fmt.format(new Date(f.lastModified()))
                    + " · " + formatSize(f.length()));
            long samples = Math.max(0, f.length() - 44) / 2;
            row.rowDur.setText(CallEntry.fmtDuration((int) (samples / wavSampleRate(f))));
            row.getRoot().setTag(row);
            row.getRoot().setOnClickListener(v -> play(f));
            row.getRoot().setOnLongClickListener(v -> {
                showActions(f);
                return true;
            });
            return row.getRoot();
        }
    }

    /** Sample rate from the WAV header (older recordings may be 16 kHz). */
    private static int wavSampleRate(File f) {
        try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
            byte[] head = new byte[28];
            if (in.read(head) == 28) {
                int rate = (head[24] & 0xFF) | ((head[25] & 0xFF) << 8)
                        | ((head[26] & 0xFF) << 16) | ((head[27] & 0xFF) << 24);
                if (rate >= 8000 && rate <= 192000) return rate;
            }
        } catch (Exception ignored) {
        }
        return CallRecorder.SAMPLE_RATE;
    }

    private static String formatSize(long bytes) {
        if (bytes >= 1024 * 1024) {
            return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024));
        }
        return String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityCallRecordingsBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);
        if (getActionBar() != null) {
            getActionBar().setDisplayHomeAsUpEnabled(true);
        }
        b.list.setAdapter(new Adapter());
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        items = CallRecorder.listRecordings(this);
        b.empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        b.list.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        ((BaseAdapter) b.list.getAdapter()).notifyDataSetChanged();
    }

    private Uri uriFor(File f) {
        return new Uri.Builder()
                .scheme("content")
                .authority(getPackageName() + ".recordings")
                .appendPath(f.getName())
                .build();
    }

    private void play(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uriFor(f), "audio/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, R.string.record_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void share(File f) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("audio/*");
            i.putExtra(Intent.EXTRA_STREAM, uriFor(f));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, getString(R.string.rec_share)));
        } catch (Exception e) {
            Toast.makeText(this, R.string.record_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void showActions(File f) {
        String[] options = {
                getString(R.string.rec_play),
                getString(R.string.rec_share),
                getString(R.string.rec_delete)
        };
        new AlertDialog.Builder(this)
                .setTitle(f.getName())
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        play(f);
                    } else if (which == 1) {
                        share(f);
                    } else {
                        new AlertDialog.Builder(this)
                                .setMessage(R.string.rec_delete_confirm)
                                .setNegativeButton(android.R.string.cancel, null)
                                .setPositiveButton(R.string.rec_delete, (dd, w) -> {
                                    if (f.delete()) {
                                        Toast.makeText(this, R.string.rec_deleted,
                                                Toast.LENGTH_SHORT).show();
                                        reload();
                                    }
                                })
                                .show();
                    }
                })
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
