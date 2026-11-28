package com.example.lordninemonitor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.graphics.Color;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.InputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE = 101;
    private TextView statusView, questView, bossView, detailView;
    private Bitmap previousBitmap;
    private TextRecognizer recognizer;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        buildUi();
    }

    private void buildUi() {
        int pad = dp(16);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        page.setBackgroundColor(Color.rgb(245, 247, 250));

        TextView title = new TextView(this);
        title.setText("LORDNINE Monitor");
        title.setTextSize(23);
        title.setTextColor(Color.rgb(25, 35, 55));
        title.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(title);

        TextView version = new TextView(this);
        version.setText("V0.2 • Local screenshot analyzer");
        version.setTextSize(13);
        version.setTextColor(Color.GRAY);
        page.addView(version);

        Button pick = new Button(this);
        pick.setText("Pilih screenshot game");
        pick.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, PICK_IMAGE);
        });
        page.addView(pick);

        statusView = section(page, "STATUS", "Menunggu screenshot...");
        questView = section(page, "QUEST", "Belum dianalisis");
        bossView = section(page, "VISUAL / AREA MERAH", "Belum dianalisis");
        detailView = section(page, "HASIL OCR", "Teks dari screenshot akan tampil di sini.");

        TextView note = new TextView(this);
        note.setText("\nV0.2 masih menganalisis screenshot yang dipilih pengguna. Belum menangkap layar VSPhone secara langsung, belum berjalan di latar belakang, dan tidak menekan tombol game.");
        note.setTextSize(12);
        note.setTextColor(Color.DKGRAY);
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private TextView section(LinearLayout parent, String heading, String initial) {
        TextView tv = new TextView(this);
        tv.setText(heading + "\n" + initial);
        tv.setTextSize(15);
        tv.setTextColor(Color.rgb(35, 45, 60));
        tv.setPadding(dp(12), dp(12), dp(12), dp(12));
        tv.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        parent.addView(tv, lp);
        return tv;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGE || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(in);
            if (in != null) in.close();
            if (bitmap == null) {
                statusView.setText("STATUS\nGagal membuka gambar.");
                return;
            }
            statusView.setText("STATUS\nMenganalisis screenshot...");
            analyze(bitmap);
        } catch (Exception e) {
            statusView.setText("STATUS\nGagal membaca gambar: " + e.getMessage());
        }
    }

    private void analyze(Bitmap bitmap) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        recognizer.process(image)
            .addOnSuccessListener(result -> {
                StringBuilder all = new StringBuilder();
                for (Text.TextBlock block : result.getTextBlocks()) {
                    all.append(block.getText()).append("\n");
                }
                String text = all.toString();
                String normalized = text.toLowerCase(Locale.ROOT);

                String questState;
                if (normalized.contains("completed")) {
                    questState = "TERDETEKSI: Completed. Perlu konfirmasi konteks panel quest.";
                } else if (normalized.contains("532 m") || normalized.matches("(?s).*\\b[0-9]{1,4}\\s*m\\b.*")) {
                    questState = "KEMUNGKINAN BERJALAN: ditemukan indikator jarak. Belum cukup untuk memastikan semua jenis quest.";
                } else if (text.trim().isEmpty()) {
                    questState = "TIDAK TERBACA: OCR tidak menemukan teks.";
                } else {
                    questState = "BELUM PASTI: tidak ditemukan penanda Completed atau indikator jarak yang dikenali.";
                }

                RedResult red = detectRed(bitmap);
                questView.setText("QUEST\n" + questState);
                bossView.setText("VISUAL / AREA MERAH\n" + red.message);
                detailView.setText("HASIL OCR\n" + (text.isEmpty() ? "(tidak ada teks terbaca)" : text));
                statusView.setText("STATUS\nAnalisis selesai. Semua pemrosesan dilakukan di perangkat.");
            })
            .addOnFailureListener(e -> statusView.setText("STATUS\nOCR gagal: " + e.getMessage()));
    }

    // Heuristic color scan only. A single image cannot prove that the floor has just turned red.
    private RedResult detectRed(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int step = Math.max(1, Math.min(width, height) / 240);
        long sampled = 0, redLike = 0;
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int c = bitmap.getPixel(x, y);
                int r = Color.red(c), g = Color.green(c), b = Color.blue(c);
                sampled++;
                if (r > 135 && r > g * 1.35 && r > b * 1.25 && g < 150) redLike++;
            }
        }
        double pct = sampled == 0 ? 0 : (100.0 * redLike / sampled);
        String msg = String.format(Locale.US,
                "Piksel bernuansa merah: %.1f%% dari sampel. Ini hanya indikasi warna, bukan bukti serangan boss.", pct);
        return new RedResult(msg);
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class RedResult {
        final String message;
        RedResult(String message) { this.message = message; }
    }

    @Override
    protected void onDestroy() {
        if (recognizer != null) recognizer.close();
        super.onDestroy();
    }
}
