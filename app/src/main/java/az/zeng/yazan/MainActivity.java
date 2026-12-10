package az.zeng.yazan;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.widget.*;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private final ArrayList<String> names = new ArrayList<>();
    private final ArrayList<Uri> uris = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private MediaPlayer player;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        root.setFitsSystemWindows(true);

        button(root, "1. İcazələri ver", () -> requestPermissions(new String[]{
                Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.POST_NOTIFICATIONS}, 1));
        button(root, "2. Xidməti yandır (Əlçatanlıq)", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        button(root, "Səsi dayandır", this::stopPlay);

        TextView t = new TextView(this);
        t.setText("Qarşı tərəfin eşidilməsi üçün zəngdə DİNAMİKİ yandırın.\nYazıya qulaq asmaq üçün üstünə toxunun:");
        root.addView(t);

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, i, id) -> play(uris.get(i)));
        root.addView(list);
        setContentView(root);
    }

    private void button(LinearLayout root, String text, Runnable action) {
        Button x = new Button(this);
        x.setText(text);
        x.setOnClickListener(v -> action.run());
        root.addView(x);
    }

    @Override protected void onResume() {
        super.onResume();
        names.clear();
        uris.clear();
        Uri base = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        try (Cursor c = getContentResolver().query(base,
                new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.DISPLAY_NAME},
                MediaStore.Audio.Media.RELATIVE_PATH + " LIKE ?", new String[]{"Recordings/ZengYazan%"},
                MediaStore.Audio.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext()) {
                uris.add(ContentUris.withAppendedId(base, c.getLong(0)));
                names.add(c.getString(1));
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void play(Uri u) {
        stopPlay();
        player = MediaPlayer.create(this, u);
        if (player == null) Toast.makeText(this, "Fayl açılmadı", Toast.LENGTH_SHORT).show();
        else player.start();
    }

    private void stopPlay() {
        if (player != null) player.release();
        player = null;
    }

    @Override protected void onDestroy() {
        stopPlay();
        super.onDestroy();
    }
}
