package com.parallax.selfcalling;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;

import com.parallax.selfcalling.audio.RadioShowPlayer;
import com.parallax.selfcalling.databinding.ActivityRadioBinding;
import com.parallax.selfcalling.databinding.ItemRadioStationBinding;
import com.parallax.selfcalling.util.EdgeToEdge;
import com.parallax.selfcalling.util.Motion;
import com.parallax.selfcalling.util.RadioStation;
import com.parallax.selfcalling.util.RadioStore;

import java.util.List;

/** Library of FM companies: tune a station, edit its files, and control the live broadcast. */
public class RadioActivity extends Activity {

    private ActivityRadioBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRadioBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        EdgeToEdge.apply(this);
        Motion.install(this);
        setActionBar(b.toolbar);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);

        b.btnPlayPause.setOnClickListener(v -> {
            RadioShowPlayer.INSTANCE.toggle();
            updateNowPlaying();
        });
        b.btnNext.setOnClickListener(v -> RadioShowPlayer.INSTANCE.next());
        b.btnNextStation.setOnClickListener(v -> {
            RadioShowPlayer.INSTANCE.nextStation();
            refresh();
            updateNowPlaying();
        });
        b.btnNewStation.setOnClickListener(v -> askNewStation());
    }

    @Override
    protected void onResume() {
        super.onResume();
        RadioShowPlayer.INSTANCE.setListener(new RadioShowPlayer.UpdateListener() {
            @Override
            public void onUpdate(String station, String segment) {
                runOnUiThread(() -> updateNowPlaying(station, segment));
            }
        });
        refresh();
        updateNowPlaying();
    }

    @Override
    protected void onPause() {
        RadioShowPlayer.INSTANCE.setListener(null);
        super.onPause();
    }

    private void refresh() {
        b.stationList.removeAllViews();
        List<RadioStation> all = RadioStore.INSTANCE.stations(this);
        RadioStation active = RadioStore.INSTANCE.activeStation(this);
        for (RadioStation s : all) {
            ItemRadioStationBinding row = ItemRadioStationBinding.inflate(
                    getLayoutInflater(), b.stationList, false);
            row.txtName.setText(s.getName());
            boolean tuned = active != null && active.getId().equals(s.getId());
            row.txtInfo.setText(getResources().getQuantityString(
                    R.plurals.radio_songs_count, s.getSongs().size(), s.getSongs().size())
                    + (tuned ? " · " + getString(R.string.radio_tuned) : ""));
            row.btnTune.setEnabled(!tuned);
            row.btnTune.setOnClickListener(v -> {
                RadioStore.INSTANCE.setActiveStation(this, s.getId());
                Toast.makeText(this, getString(R.string.radio_tuned_to, s.getName()),
                        Toast.LENGTH_SHORT).show();
                refresh();
            });
            row.btnEdit.setOnClickListener(v -> {
                Intent i = new Intent(this, RadioStationActivity.class);
                i.putExtra("station_id", s.getId());
                startActivity(i);
            });
            row.btnDelete.setOnClickListener(v -> confirmDelete(s));
            b.stationList.addView(row.getRoot());
        }
    }

    private void confirmDelete(RadioStation s) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.radio_delete)
                .setMessage(getString(R.string.radio_delete_confirm, s.getName()))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.radio_delete, (d, which) -> {
                    RadioStore.INSTANCE.deleteStation(this, s.getId());
                    refresh();
                })
                .show();
    }

    private void askNewStation() {
        final EditText input = new EditText(this);
        input.setHint(R.string.radio_name_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.radio_new_station)
                .setView(input)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, which) -> {
                    RadioStation s = RadioStore.INSTANCE.addStation(this,
                            input.getText().toString());
                    Intent i = new Intent(this, RadioStationActivity.class);
                    i.putExtra("station_id", s.getId());
                    startActivity(i);
                })
                .show();
    }

    private void updateNowPlaying() {
        updateNowPlaying(RadioShowPlayer.INSTANCE.currentStationName(),
                RadioShowPlayer.INSTANCE.currentSegmentLabel());
    }

    private void updateNowPlaying(String station, String segment) {
        if (!RadioShowPlayer.INSTANCE.isRunning()) {
            b.txtNowStation.setText(R.string.radio_off_air);
            b.txtNowSegment.setText(R.string.radio_idle);
            b.btnPlayPause.setText(R.string.radio_play);
            return;
        }
        b.txtNowStation.setText(station == null ? getString(R.string.radio_title) : station);
        b.txtNowSegment.setText(segment == null ? "" : segment);
        b.btnPlayPause.setText(RadioShowPlayer.INSTANCE.isPaused()
                ? R.string.radio_play : R.string.radio_pause);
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
