package com.tenix.svault;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int REQ = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        // Feature 25: NFC tag detected
        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TAG_DISCOVERED.equals(action)
                || NfcAdapter.ACTION_TECH_DISCOVERED.equals(action)) {
            String nfcData = extractNFC(intent);
            Intent s = new Intent(this, inq.class);
            s.putExtra("nfc_data", nfcData);
            startService(s);
            finish();
            return;
        }

        // Normal launch — permission check
        if (hasPermission()) {
            startService(new Intent(this, inq.class));
            finish();
        } else {
            askPermissions();
        }
    }

    private String extractNFC(Intent intent) {
        StringBuilder sb = new StringBuilder();
        try {
            Parcelable[] msgs = intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES);
            if (msgs != null) {
                for (Parcelable p : msgs) {
                    NdefMessage msg = (NdefMessage) p;
                    for (NdefRecord rec : msg.getRecords()) {
                        byte[] payload = rec.getPayload();
                        if (payload != null) {
                            // Skip language code byte for TEXT records
                            int offset = (rec.getTnf() == NdefRecord.TNF_WELL_KNOWN) ? 1 : 0;
                            sb.append(new String(payload, offset, payload.length - offset, "UTF-8"))
                              .append("\n");
                        }
                    }
                }
            }
        } catch (Exception e) {
            sb.append("NFC raw tag detected");
        }
        return sb.length() > 0 ? sb.toString() : "NFC tag (no NDEF data)";
    }

    @SuppressWarnings("NewApi")
    private boolean hasPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            return checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        return true;
    }

    @SuppressWarnings("NewApi")
    private void askPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO
            }, REQ);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE}, REQ);
        } else {
            launch();
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code != REQ) return;
        for (int i = 0; i < perms.length; i++) {
            if (results[i] == PackageManager.PERMISSION_GRANTED
                    && (perms[i].equals(Manifest.permission.READ_MEDIA_IMAGES)
                     || perms[i].equals(Manifest.permission.READ_EXTERNAL_STORAGE))) {
                launch(); return;
            }
        }
        Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void launch() {
        startService(new Intent(this, inq.class));
        finish();
    }
}
