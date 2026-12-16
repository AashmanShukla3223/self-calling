package com.parallax.selfcalling;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import com.parallax.selfcalling.audio.RadioSpeech;
import com.parallax.selfcalling.databinding.ActivityStationBinding;
import com.parallax.selfcalling.databinding.ItemRadioClipBinding;
import com.parallax.selfcalling.databinding.ItemRadioSongBinding;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;
import com.parallax.selfcalling.util.RadioClip;
import com.parallax.selfcalling.util.RadioStation;
import com.parallax.selfcalling.util.RadioStore;
import com.parallax.selfcalling.util.RadioTrack;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Edits one FM company: supply an audio file for every slot, with optional text fallback. */
public class RadioStationActivity extends Activity {

    private static final int REQ_INTRO = 100;
    private static final int REQ_AD = 110;
    private static final int REQ_COMPANY = 200;
    private static final int REQ_SONG = 300;

    private ActivityStationBinding b;
    private RadioStation station;
    private ClipRow introRow;
    private final List<ClipRow> adRows = new ArrayList<>();
    private ClipRow companyRow;
    private final List<SongRow> songRows = new ArrayList<>();

    private static class ClipRow {
        final ItemRadioClipBinding view;
        final RadioClip clip;
        final String label;

        ClipRow(LinearLayout parent, String label, RadioClip clip, int requestCode) {
            this.clip = clip;
            this.label = label;
            this.view = ItemRadioClipBinding.inflate(
                    android.view.LayoutInflater.from(parent.getContext()), parent, false);
            this.view.txtLabel.setText(label);
            this.view.txtFile.setText(fileName(clip.getPath()));
            this.view.editFallback.setText(clip.getFallbackText());
            this.view.btnPick.setTag(requestCode);
        }

        void applyToClip() {
            clip.setFallbackText(view.editFallback.getText().toString().trim());
        }
    }

    private static class SongRow {
        final ItemRadioSongBinding view;
        final RadioTrack track;

        SongRow(LinearLayout parent, RadioTrack track) {
            this.track = track;
            this.view = ItemRadioSongBinding.inflate(
                    android.view.LayoutInflater.from(parent.getContext()), parent, false);
            this.view.txtTitle.setText(titleOf(track));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityStationBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        station = RadioStore.INSTANCE.find(this, getIntent().getStringExtra("station_id"));
        if (station == null) {
            finish();
            return;
        }
        b.editName.setText(station.getName());

        introRow = new ClipRow(b.introContainer, getString(R.string.radio_intro),
                station.getIntro(), REQ_INTRO);
        b.introContainer.addView(introRow.view.getRoot());

        for (int i = 0; i < 5; i++) {
            ClipRow row = new ClipRow(b.adsContainer, getString(R.string.radio_ad_number, i + 1),
                    station.getAds().get(i), REQ_AD + i);
            adRows.add(row);
            b.adsContainer.addView(row.view.getRoot());
        }

        companyRow = new ClipRow(b.companyContainer, getString(R.string.radio_company_song),
                station.getCompanySong(), REQ_COMPANY);
        b.companyContainer.addView(companyRow.view.getRoot());

        for (RadioTrack t : station.getSongs()) addSongRow(t, false);
        wireClipPick(introRow);
        for (ClipRow row : adRows) wireClipPick(row);
        wireClipPick(companyRow);

        b.btnAddAudio.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("audio/*");
            startActivityForResult(Intent.createChooser(i, getString(R.string.radio_add_audio)),
                    REQ_SONG);
        });

        b.btnAddLyrics.setOnClickListener(v -> askLyrics());
        b.btnSave.setOnClickListener(v -> save(false));
        b.btnRegen.setOnClickListener(v -> save(true));
    }

    private void wireClipPick(ClipRow row) {
        row.view.btnPick.setOnClickListener(v ->
                pickAudio((Integer) row.view.btnPick.getTag()));
    }

    private void pickAudio(int requestCode) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("audio/*");
        startActivityForResult(Intent.createChooser(i, getString(R.string.radio_choose_file)),
                requestCode);
    }

    private void askLyrics() {
        final EditText input = new EditText(this);
        input.setHint(R.string.radio_lyrics_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.radio_add_lyrics)
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) {
                        Toast.makeText(this, R.string.radio_lyrics_empty, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    RadioTrack track = new RadioTrack();
                    track.setId(UUID.randomUUID().toString());
                    track.setFallbackText(text);
                    track.setTitle("Lyrics " + (songRows.size() + 1));
                    addSongRow(track, true);
                })
                .show();
    }

    private void addSongRow(RadioTrack track, boolean appendToModel) {
        SongRow row = new SongRow(b.songList, track);
        row.view.btnUp.setOnClickListener(v -> moveSong(row, -1));
        row.view.btnDown.setOnClickListener(v -> moveSong(row, 1));
        row.view.btnRemove.setOnClickListener(v -> {
            int i = songRows.indexOf(row);
            if (i >= 0) {
                songRows.remove(i);
                b.songList.removeView(row.view.getRoot());
            }
        });
        songRows.add(row);
        b.songList.addView(row.view.getRoot());
        if (appendToModel) station.getSongs().add(track);
    }

    private void moveSong(SongRow row, int delta) {
        int from = songRows.indexOf(row);
        int to = from + delta;
        if (from < 0 || to < 0 || to >= songRows.size()) return;
        songRows.remove(from);
        songRows.add(to, row);
        b.songList.removeView(row.view.getRoot());
        b.songList.addView(row.view.getRoot(), to);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode >= REQ_AD && requestCode < REQ_AD + 5) {
            ClipRow row = adRows.get(requestCode - REQ_AD);
            assignFile(row, uri);
        } else if (requestCode == REQ_INTRO) {
            assignFile(introRow, uri);
        } else if (requestCode == REQ_COMPANY) {
            assignFile(companyRow, uri);
        } else if (requestCode == REQ_SONG) {
            String path = copyIntoStation(uri, "song");
            if (path == null) {
                Toast.makeText(this, R.string.radio_import_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            RadioTrack track = new RadioTrack();
            track.setId(UUID.randomUUID().toString());
            track.setPath(path);
            track.setTitle(fileName(path));
            addSongRow(track, true);
        }
    }

    private void assignFile(ClipRow row, Uri uri) {
        String path = copyIntoStation(uri, "audio");
        if (path == null) {
            Toast.makeText(this, R.string.radio_import_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        row.clip.setPath(path);
        row.view.txtFile.setText(fileName(path));
    }

    private String copyIntoStation(Uri uri, String prefix) {
        File out = null;
        try {
            File dir = RadioStore.INSTANCE.dir(this, station.getId());
            out = new File(dir, prefix + "_" + System.currentTimeMillis() + "_"
                    + sanitize(queryName(uri)));
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream fout = new FileOutputStream(out)) {
                if (in == null) throw new IllegalStateException("Cannot open audio");
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) fout.write(buf, 0, n);
            }
            return out.getAbsolutePath();
        } catch (Exception e) {
            // Don't leave a truncated file behind to be played later.
            if (out != null && out.exists()) out.delete();
            return null;
        }
    }

    private void save(boolean regenerate) {
        station.setName(b.editName.getText().toString().trim());
        if (station.getName().isEmpty()) station.setName(getString(R.string.radio_name_hint));

        introRow.applyToClip();
        for (ClipRow row : adRows) row.applyToClip();
        companyRow.applyToClip();

        station.getSongs().clear();
        for (SongRow row : songRows) station.getSongs().add(row.track);

        List<SynthesisTask> tasks = new ArrayList<>();
        if (regenerate) RadioSpeech.INSTANCE.clearCached(this, station.getId());
        collectTasks(tasks, introRow, "intro", regenerate);
        for (int i = 0; i < adRows.size(); i++) {
            collectTasks(tasks, adRows.get(i), "ad" + (i + 1), regenerate);
        }
        collectTasks(tasks, companyRow, "company", regenerate);
        for (SongRow row : songRows) {
            RadioTrack t = row.track;
            String text = t.getFallbackText() == null ? "" : t.getFallbackText().trim();
            String path = t.getPath();
            boolean needs = !text.isEmpty()
                    && (regenerate || path == null || !new File(path).canRead());
            if (needs) {
                File out = new File(RadioStore.INSTANCE.dir(this, station.getId()),
                        "tts_" + t.getId() + ".wav");
                if (out.exists()) out.delete();
                tasks.add(new SynthesisTask(text, out, generated -> t.setPath(generated)));
            }
        }

        if (tasks.isEmpty()) {
            RadioStore.INSTANCE.saveStation(this, station);
            Toast.makeText(this, R.string.radio_saved, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        ProgressDialog progress = new ProgressDialog(this);
        progress.setMessage(getString(R.string.radio_preparing));
        progress.setCancelable(false);
        progress.show();
        runTasks(tasks, 0, progress);
    }

    private void collectTasks(List<SynthesisTask> tasks, ClipRow row, String key,
                              boolean regenerate) {
        row.applyToClip();
        RadioClip clip = row.clip;
        String text = clip.getFallbackText() == null ? "" : clip.getFallbackText().trim();
        String path = clip.getPath();
        boolean needs = !text.isEmpty()
                && (regenerate || path == null || !new File(path).canRead());
        if (needs) {
            File out = new File(RadioStore.INSTANCE.dir(this, station.getId()),
                    "tts_" + key + ".wav");
            if (out.exists()) out.delete();
            tasks.add(new SynthesisTask(text, out, generated -> clip.setPath(generated)));
        }
    }

    private void runTasks(List<SynthesisTask> tasks, int index, ProgressDialog progress) {
        if (index >= tasks.size()) {
            progress.dismiss();
            RadioStore.INSTANCE.saveStation(this, station);
            Toast.makeText(this, R.string.radio_saved, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        SynthesisTask task = tasks.get(index);
        RadioSpeech.INSTANCE.synthesize(this, task.text, task.out, ok -> {
            if (ok) task.apply.set(task.out.getAbsolutePath());
            runTasks(tasks, index + 1, progress);
        });
    }

    /** Avoids java.util.function (API 24+) on the minSdk 23 baseline. */
    private interface PathSetter {
        void set(String path);
    }

    private static class SynthesisTask {
        final String text;
        final File out;
        final PathSetter apply;

        SynthesisTask(String text, File out, PathSetter apply) {
            this.text = text;
            this.out = out;
            this.apply = apply;
        }
    }

    private String queryName(Uri uri) {
        String name = "audio";
        Cursor cur = null;
        try {
            cur = getContentResolver().query(uri, null, null, null, null);
            if (cur != null && cur.moveToFirst()) {
                int col = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (col >= 0 && cur.getString(col) != null) name = cur.getString(col);
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return name;
    }

    private static String sanitize(String name) {
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return name.length() > 60 ? name.substring(name.length() - 60) : name;
    }

    private static String fileName(String path) {
        if (path == null || path.isEmpty()) return "";
        return new File(path).getName();
    }

    private static String titleOf(RadioTrack t) {
        if (t.getTitle() != null && !t.getTitle().isEmpty()) return t.getTitle();
        String p = t.getPath();
        return p == null ? "(lyrics)" : fileName(p);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
