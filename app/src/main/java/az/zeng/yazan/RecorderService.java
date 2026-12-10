package az.zeng.yazan;

import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.*;

public class RecorderService extends AccessibilityService {
    private MediaRecorder recorder;
    private ParcelFileDescriptor file;
    private Uri uri;
    private TelephonyManager phone;
    private CallListener listener;

    private class CallListener extends TelephonyCallback implements TelephonyCallback.CallStateListener {
        public void onCallStateChanged(int state) {
            if (state == TelephonyManager.CALL_STATE_OFFHOOK) start();
            else if (state == TelephonyManager.CALL_STATE_IDLE) stop();
        }
    }

    @Override protected void onServiceConnected() {
        if (checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            toast("Əvvəl icazələri verin, sonra xidməti söndürüb yenidən yandırın");
            return;
        }
        phone = getSystemService(TelephonyManager.class);
        listener = new CallListener();
        phone.registerTelephonyCallback(getMainExecutor(), listener);
    }

    private void start() {
        if (recorder != null) return;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("rec", "Yazma", NotificationManager.IMPORTANCE_LOW));
            Notification n = new Notification.Builder(this, "rec")
                    .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                    .setContentTitle("Zəng yazılır").build();
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);

            ContentValues v = new ContentValues();
            v.put(MediaStore.Audio.Media.DISPLAY_NAME,
                    "Zeng_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date()) + ".m4a");
            v.put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4");
            v.put(MediaStore.Audio.Media.RELATIVE_PATH, "Recordings/ZengYazan");
            uri = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, v);
            file = getContentResolver().openFileDescriptor(uri, "w");

            recorder = new MediaRecorder(this);
            recorder.setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setAudioSamplingRate(44100);
            recorder.setAudioEncodingBitRate(128000);
            recorder.setOutputFile(file.getFileDescriptor());
            recorder.prepare();
            recorder.start();
        } catch (Exception e) {
            toast("Yazmaq alınmadı: " + e.getMessage());
            release(true);
        }
    }

    private void stop() {
        if (recorder == null) return;
        boolean failed = false;
        try { recorder.stop(); } catch (RuntimeException e) { failed = true; }
        release(failed);
        if (!failed) toast("Zəng yadda saxlanıldı");
    }

    private void release(boolean delete) {
        if (recorder != null) recorder.release();
        recorder = null;
        try { if (file != null) file.close(); } catch (Exception ignored) { }
        file = null;
        if (delete && uri != null) getContentResolver().delete(uri, null, null);
        uri = null;
        stopForeground(STOP_FOREGROUND_REMOVE);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        stop();
        if (phone != null) phone.unregisterTelephonyCallback(listener);
        super.onDestroy();
    }
}
