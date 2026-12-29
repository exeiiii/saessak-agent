package com.exe.agentapp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Size;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import android.util.Base64;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(16, 21, 16);
    private static final int CARD = Color.rgb(28, 36, 28);
    private static final int ACCENT = Color.rgb(155, 225, 93);
    private static final int TEXT = Color.rgb(240, 245, 238);
    private static final int MUTED = Color.rgb(170, 185, 168);

    private EditText commandInput;
    private EditText titleInput;
    private EditText bodyInput;
    private TextView logView;
    private ScrollView logScroll;
    private ImageView previewView;
    private TextView attachInfo;

    private static final int REQ_PHOTO = 1001;
    private static final int REQ_VIDEO = 1002;
    private static final int REQ_GALLERY = 1003;
    private static final int REQ_FILE = 1004;
    private final ArrayList<Uri> attachments = new ArrayList<>();
    private File pendingCaptureFile;
    private Uri pendingCaptureUri;

    private final Map<String, String> portals = new LinkedHashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        portals.put("네이버", "https://www.naver.com");
        portals.put("구글", "https://www.google.com");
        portals.put("유튜브", "https://www.youtube.com");
        portals.put("다음", "https://www.daum.net");
        portals.put("쿠팡", "https://www.coupang.com");
        portals.put("깃허브", "https://github.com");
        portals.put("github", "https://github.com");
        buildUi();
        if (savedInstanceState != null) {
            ArrayList<String> saved = savedInstanceState.getStringArrayList("attachments");
            if (saved != null) {
                for (String u : saved) attachments.add(Uri.parse(u));
                refreshAttachUi();
            }
            String pending = savedInstanceState.getString("pendingCapturePath");
            if (pending != null) {
                pendingCaptureFile = new File(pending);
                pendingCaptureUri = SharedFileProvider.uriForFile(this, pendingCaptureFile);
            }
        }
        log("새싹 에이전트 준비 완료. 명령을 입력하면 바로 실행해요.");
        log("예: 네이버 열어줘 / 유튜브 열어줘 / 드로이드포드 열어줘 / https://example.com");
        log("실행 백엔드는 DroidPod(MIT 오픈소스) 연동을 권장해요. 아래 'DroidPod 열기' 버튼으로 확인할 수 있어요.");
    }

    private GradientDrawable rounded(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private EditText input(String hint, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(MUTED);
        e.setTextColor(TEXT);
        e.setTextSize(16);
        e.setBackground(rounded(CARD, dp(14)));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        if (multiline) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(3);
            e.setGravity(Gravity.TOP);
        } else {
            e.setSingleLine(true);
        }
        return e;
    }

    private Button button(String s, boolean primary) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.rgb(18, 28, 14) : TEXT);
        b.setBackground(rounded(primary ? ACCENT : CARD, dp(14)));
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        return b;
    }

    private LinearLayout row(Button... buttons) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (Button b : buttons) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            r.addView(b, lp);
        }
        return r;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(28));
        scroll.addView(root);

        root.addView(label("🌱 새싹 에이전트", 26, TEXT, true));
        TextView sub = label("명령을 입력하면 실제로 실행해요. 가짜 큐가 아니에요.", 14, MUTED, false);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        commandInput = input("명령 입력: 네이버 열어줘", false);
        commandInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        commandInput.setOnEditorActionListener((v, actionId, event) -> {
            runCommand();
            return true;
        });
        root.addView(commandInput);

        Button run = button("실행", true);
        run.setOnClickListener(v -> runCommand());
        LinearLayout.LayoutParams runLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        runLp.setMargins(0, dp(8), 0, dp(8));
        root.addView(run, runLp);

        Button naver = button("네이버 열기", false);
        naver.setOnClickListener(v -> openUrl("https://www.naver.com", "네이버"));
        Button google = button("구글 열기", false);
        google.setOnClickListener(v -> openUrl("https://www.google.com", "구글"));
        Button youtube = button("유튜브 열기", false);
        youtube.setOnClickListener(v -> openUrl("https://www.youtube.com", "유튜브"));
        root.addView(row(naver, google, youtube));

        Button droidpod = button("DroidPod 열기", false);
        droidpod.setOnClickListener(v -> launchPackage("me.hyunseob.droidpod", "DroidPod"));
        Button a11y = button("접근성 설정", false);
        a11y.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                log("접근성 설정 화면을 열었어요. '새싹 에이전트 접근성'을 켜면 뒤로/홈/화면 읽기가 동작해요.");
            } catch (Exception e) {
                log("접근성 설정을 열지 못했어요: " + e.getMessage());
            }
        });
        root.addView(row(droidpod, a11y));

        Button back = button("뒤로", false);
        back.setOnClickListener(v -> globalAction(true));
        Button home = button("홈", false);
        home.setOnClickListener(v -> globalAction(false));
        Button read = button("화면 텍스트 읽기", false);
        read.setOnClickListener(v -> readScreen());
        root.addView(row(back, home, read));

        TextView writeTitle = label("글쓰기", 19, TEXT, true);
        writeTitle.setPadding(0, dp(20), 0, dp(8));
        root.addView(writeTitle);
        titleInput = input("제목", false);
        root.addView(titleInput);
        bodyInput = input("본문", true);
        LinearLayout.LayoutParams bodyLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyLp.setMargins(0, dp(8), 0, dp(8));
        root.addView(bodyInput, bodyLp);

        TextView attachTitle = label("카메라·사진·동영상·파일 첨부", 17, TEXT, true);
        attachTitle.setPadding(0, dp(16), 0, dp(6));
        root.addView(attachTitle);
        previewView = new ImageView(this);
        previewView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewView.setBackground(rounded(CARD, dp(14)));
        previewView.setVisibility(View.GONE);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(220));
        previewLp.setMargins(0, dp(4), 0, dp(6));
        root.addView(previewView, previewLp);
        attachInfo = label("첨부 없음. 촬영하거나 갤러리·파일에서 골라줘.", 13, MUTED, false);
        attachInfo.setPadding(0, dp(2), 0, dp(6));
        root.addView(attachInfo);
        Button takePhoto = button("📷 사진 촬영", false);
        takePhoto.setOnClickListener(v -> captureMedia(true));
        Button takeVideo = button("🎥 동영상 촬영", false);
        takeVideo.setOnClickListener(v -> captureMedia(false));
        root.addView(row(takePhoto, takeVideo));
        Button gallery = button("🖼 갤러리에서 선택", false);
        gallery.setOnClickListener(v -> pickMedia());
        Button filePick = button("📁 파일 선택", false);
        filePick.setOnClickListener(v -> pickFile());
        root.addView(row(gallery, filePick));
        Button shareAttach = button("첨부만 공유", false);
        shareAttach.setOnClickListener(v -> shareAttachmentsOnly());
        Button clearAttach = button("첨부 지우기", false);
        clearAttach.setOnClickListener(v -> clearAttachments());
        root.addView(row(shareAttach, clearAttach));

        Button share = button("공유해서 게시하기", true);
        share.setOnClickListener(v -> sharePost());
        Button copy = button("클립보드 복사", false);
        copy.setOnClickListener(v -> copyPost());
        root.addView(row(share, copy));
        TextView note = label("게시는 공유 대상 앱에서 네가 확정해요. 자동 게시·결제·삭제는 하지 않아요.", 12, MUTED, false);
        note.setPadding(0, dp(6), 0, dp(4));
        root.addView(note);

        Button update = button("🔄 업데이트 확인", true);
        update.setOnClickListener(v -> checkUpdate());
        LinearLayout.LayoutParams updLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        updLp.setMargins(0, dp(10), 0, 0);
        root.addView(update, updLp);

        Button license = button("오픈소스·라이선스 고지", false);
        license.setOnClickListener(v -> showLicense());
        LinearLayout.LayoutParams licLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        licLp.setMargins(0, dp(10), 0, dp(14));
        root.addView(license, licLp);

        root.addView(label("실행 로그", 17, TEXT, true));
        logScroll = new ScrollView(this);
        logScroll.setBackground(rounded(CARD, dp(14)));
        logView = label("", 14, TEXT, false);
        logView.setPadding(dp(14), dp(12), dp(14), dp(12));
        logScroll.addView(logView);
        LinearLayout.LayoutParams logLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(240));
        logLp.setMargins(0, dp(8), 0, 0);
        root.addView(logScroll, logLp);

        setContentView(scroll);
    }

    private void log(String s) {
        runOnUiThread(() -> {
            logView.append(s + "\n");
            logScroll.post(() -> logScroll.fullScroll(View.FOCUS_DOWN));
        });
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private void runCommand() {
        String raw = commandInput.getText().toString().trim();
        if (raw.isEmpty()) {
            toast("명령을 입력해줘");
            return;
        }
        log("▶ " + raw);
        String cmd = raw.toLowerCase(Locale.ROOT);

        if (cmd.startsWith("http://") || cmd.startsWith("https://") || cmd.matches("^[\\w-]+(\\.[\\w-]+)+(/.*)?$")) {
            String url = cmd.startsWith("http") ? raw : "https://" + raw;
            openUrl(url, url);
            return;
        }
        for (Map.Entry<String, String> e : portals.entrySet()) {
            if (cmd.contains(e.getKey())) {
                openUrl(e.getValue(), e.getKey());
                return;
            }
        }
        if (cmd.contains("드로이드포드") || cmd.contains("droidpod")) {
            launchPackage("me.hyunseob.droidpod", "DroidPod");
            return;
        }
        if (cmd.contains("뒤로")) { globalAction(true); return; }
        if (cmd.contains("홈")) { globalAction(false); return; }
        if (cmd.contains("화면") && (cmd.contains("읽") || cmd.contains("텍스트"))) { readScreen(); return; }
        if (cmd.contains("동영상") && (cmd.contains("촬영") || cmd.contains("찍"))) { captureMedia(false); return; }
        if ((cmd.contains("카메라") || cmd.contains("사진")) && (cmd.contains("촬영") || cmd.contains("찍") || cmd.contains("열"))) { captureMedia(true); return; }
        if (cmd.contains("갤러리")) { pickMedia(); return; }
        if (cmd.contains("파일") && (cmd.contains("선택") || cmd.contains("첨부") || cmd.contains("열"))) { pickFile(); return; }
        if (cmd.contains("글쓰기") || cmd.contains("글 써")) {
            titleInput.requestFocus();
            log("글쓰기 칸으로 이동했어요. 제목·본문을 쓰고 '공유해서 게시하기'를 눌러줘.");
            return;
        }
        if (cmd.contains("업데이트")) { checkUpdate(); return; }
        if (cmd.contains("접근성")) {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } catch (Exception ignored) {}
            log("접근성 설정 화면을 열었어요.");
            return;
        }
        // 앱 이름으로 실행 시도: 명령에서 동사 제거
        String name = raw.replaceAll("(열어줘|열어|실행해줘|실행|켜줘|켜|좀|앱)", "").trim();
        if (!name.isEmpty() && launchAppByName(name)) return;
        log("실행할 방법을 못 찾았어요. 포털 이름, URL, 설치된 앱 이름으로 말해줘. 예: 네이버 열어줘");
    }

    private void openUrl(String url, String label) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
            log("✔ " + label + " 열기 실행: " + url);
        } catch (Exception e) {
            log("✘ 열기 실패: " + e.getMessage());
        }
    }

    private boolean launchPackage(String pkg, String label) {
        Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) {
            log("✘ " + label + " 앱을 찾지 못했어요 (패키지 " + pkg + "). 설치돼 있는지 확인해줘.");
            toast(label + " 앱이 없어요");
            return false;
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        log("✔ " + label + " 앱 실행");
        return true;
    }

    private boolean launchAppByName(String name) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(main, 0);
        String needle = name.toLowerCase(Locale.ROOT).replace(" ", "");
        ResolveInfo best = null;
        for (ResolveInfo ri : apps) {
            String label = ri.loadLabel(pm).toString();
            String norm = label.toLowerCase(Locale.ROOT).replace(" ", "");
            if (norm.equals(needle)) { best = ri; break; }
            if (best == null && norm.contains(needle)) best = ri;
        }
        if (best == null) return false;
        String label = best.loadLabel(pm).toString();
        return launchPackage(best.activityInfo.packageName, label);
    }

    private String postText() {
        String t = titleInput.getText().toString().trim();
        String b = bodyInput.getText().toString().trim();
        if (t.isEmpty()) return b;
        if (b.isEmpty()) return t;
        return t + "\n\n" + b;
    }

    private void sharePost() {
        String text = postText();
        if (text.isEmpty() && attachments.isEmpty()) { toast("제목·본문을 쓰거나 첨부를 골라줘"); return; }
        Intent i = buildShareIntent(text);
        startActivity(Intent.createChooser(i, "게시할 앱 선택"));
        log("✔ 공유 화면을 열었어요. 첨부 " + attachments.size() + "개. 대상 앱에서 게시를 확정해줘.");
    }

    private void shareAttachmentsOnly() {
        if (attachments.isEmpty()) { toast("먼저 첨부를 골라줘"); return; }
        Intent i = buildShareIntent("");
        startActivity(Intent.createChooser(i, "첨부 보낼 앱 선택"));
        log("✔ 첨부 " + attachments.size() + "개 공유 화면을 열었어요.");
    }

    private Intent buildShareIntent(String text) {
        Intent i;
        if (attachments.isEmpty()) {
            i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
        } else if (attachments.size() == 1) {
            i = new Intent(Intent.ACTION_SEND);
            i.setType(mimeOf(attachments.get(0)));
            i.putExtra(Intent.EXTRA_STREAM, attachments.get(0));
        } else {
            i = new Intent(Intent.ACTION_SEND_MULTIPLE);
            i.setType(commonMime());
            i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<>(attachments));
        }
        if (!attachments.isEmpty()) {
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ClipData clip = ClipData.newUri(getContentResolver(), "attachments", attachments.get(0));
            for (int k = 1; k < attachments.size(); k++) {
                clip.addItem(new ClipData.Item(attachments.get(k)));
            }
            i.setClipData(clip);
        }
        i.putExtra(Intent.EXTRA_SUBJECT, titleInput.getText().toString().trim());
        if (text != null && !text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
        return i;
    }

    private String mimeOf(Uri uri) {
        String mime = null;
        try { mime = getContentResolver().getType(uri); } catch (Exception ignored) {}
        return (mime == null || mime.isEmpty()) ? "*/*" : mime;
    }

    private String commonMime() {
        String top = null;
        for (Uri u : attachments) {
            String m = mimeOf(u);
            String t = m.contains("/") ? m.substring(0, m.indexOf('/')) : "*";
            if (top == null) top = t;
            else if (!top.equals(t)) return "*/*";
        }
        return top == null ? "*/*" : top + "/*";
    }

    // ---------- 카메라·갤러리·파일 ----------
    private void captureMedia(boolean photo) {
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(new Date());
            String name = (photo ? "IMG_" : "VID_") + stamp + (photo ? ".jpg" : ".mp4");
            pendingCaptureFile = new File(SharedFileProvider.sharedDir(this), name);
            pendingCaptureUri = SharedFileProvider.uriForFile(this, pendingCaptureFile);
            Intent i = new Intent(photo
                    ? MediaStore.ACTION_IMAGE_CAPTURE
                    : MediaStore.ACTION_VIDEO_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, pendingCaptureUri);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            i.setClipData(ClipData.newUri(getContentResolver(), name, pendingCaptureUri));
            for (ResolveInfo ri : getPackageManager().queryIntentActivities(i, 0)) {
                grantUriPermission(ri.activityInfo.packageName, pendingCaptureUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }
            if (i.resolveActivity(getPackageManager()) == null) {
                log("✘ 카메라 앱을 찾지 못했어요.");
                toast("카메라 앱이 없어요");
                return;
            }
            startActivityForResult(i, photo ? REQ_PHOTO : REQ_VIDEO);
            log((photo ? "📷 사진" : "🎥 동영상") + " 촬영 화면을 열었어요. 찍고 돌아오면 첨부에 들어가요.");
        } catch (Exception e) {
            log("✘ 촬영 시작 실패: " + e.getMessage());
        }
    }

    private void pickMedia() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_GALLERY);
        log("🖼 갤러리 선택 화면을 열었어요. 여러 개 고를 수 있어요.");
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(i, REQ_FILE);
        log("📁 파일 선택 화면을 열었어요. 문서 등 여러 개 고를 수 있어요.");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) {
            if (requestCode == REQ_PHOTO || requestCode == REQ_VIDEO
                    || requestCode == REQ_GALLERY || requestCode == REQ_FILE) {
                log("선택을 취소했어요.");
            }
            return;
        }
        if (requestCode == REQ_PHOTO || requestCode == REQ_VIDEO) {
            Uri uri = pendingCaptureUri;
            if (uri == null && data != null) uri = data.getData();
            if (uri != null && pendingCaptureFile != null && pendingCaptureFile.length() > 0) {
                addAttachment(uri);
            } else if (uri != null && pendingCaptureFile == null) {
                addAttachment(uri);
            } else {
                log("✘ 촬영 결과를 찾지 못했어요. 다시 찍어줘.");
            }
            return;
        }
        if (requestCode == REQ_GALLERY || requestCode == REQ_FILE) {
            if (data == null) return;
            int added = 0;
            if (data.getClipData() != null) {
                for (int k = 0; k < data.getClipData().getItemCount(); k++) {
                    Uri u = data.getClipData().getItemAt(k).getUri();
                    if (u != null) { takePersistable(u, data); addAttachment(u); added++; }
                }
            } else if (data.getData() != null) {
                takePersistable(data.getData(), data);
                addAttachment(data.getData());
                added++;
            }
            if (added == 0) log("선택한 파일이 없어요.");
        }
    }

    private void takePersistable(Uri uri, Intent data) {
        try {
            int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
            if (flags != 0) getContentResolver().takePersistableUriPermission(uri, flags);
        } catch (Exception ignored) {}
    }

    private void addAttachment(Uri uri) {
        if (!attachments.contains(uri)) attachments.add(uri);
        refreshAttachUi();
        log("✔ 첨부 추가: " + describe(uri));
    }

    private void clearAttachments() {
        attachments.clear();
        refreshAttachUi();
        log("첨부를 지웠어요.");
    }

    private String describe(Uri uri) {
        String name = null;
        long size = -1;
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE},
                null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int si = c.getColumnIndex(OpenableColumns.SIZE);
                if (ni >= 0) name = c.getString(ni);
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si);
            }
        } catch (Exception ignored) {}
        if (name == null) name = uri.getLastPathSegment();
        if (name == null) name = uri.toString();
        return name + (size >= 0 ? " (" + formatSize(size) + ")" : "")
                + " · " + mimeOf(uri);
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + "B";
        if (bytes < 1024 * 1024) return String.format(Locale.ROOT, "%.1fKB", bytes / 1024.0);
        return String.format(Locale.ROOT, "%.1fMB", bytes / (1024.0 * 1024.0));
    }

    private void refreshAttachUi() {
        if (attachInfo == null) return;
        if (attachments.isEmpty()) {
            attachInfo.setText("첨부 없음. 촬영하거나 갤러리·파일에서 골라줘.");
            previewView.setVisibility(View.GONE);
            previewView.setImageBitmap(null);
            return;
        }
        StringBuilder sb = new StringBuilder("첨부 " + attachments.size() + "개\n");
        for (Uri u : attachments) sb.append("• ").append(describe(u)).append("\n");
        attachInfo.setText(sb.toString().trim());
        showPreview(attachments.get(attachments.size() - 1));
    }

    private void showPreview(Uri uri) {
        String mime = mimeOf(uri);
        try {
            Bitmap bmp = null;
            if (mime.startsWith("image/")) {
                bmp = decodeSampled(uri, 1024);
            } else if (mime.startsWith("video/") && Build.VERSION.SDK_INT >= 29) {
                bmp = getContentResolver().loadThumbnail(uri, new Size(720, 720), null);
            }
            if (bmp != null) {
                previewView.setImageBitmap(bmp);
                previewView.setVisibility(View.VISIBLE);
            } else {
                previewView.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            previewView.setVisibility(View.GONE);
        }
    }

    private Bitmap decodeSampled(Uri uri, int maxDim) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> saved = new ArrayList<>();
        for (Uri u : attachments) saved.add(u.toString());
        outState.putStringArrayList("attachments", saved);
        if (pendingCaptureFile != null) {
            outState.putString("pendingCapturePath", pendingCaptureFile.getAbsolutePath());
        }
    }

    private void copyPost() {
        String text = postText();
        if (text.isEmpty()) { toast("제목이나 본문을 써줘"); return; }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("post", text));
        log("✔ 클립보드에 복사했어요. 원하는 앱에 붙여넣어줘.");
        toast("복사 완료");
    }

    private void globalAction(boolean back) {
        AgentAccessibilityService s = AgentAccessibilityService.instance;
        if (s == null) {
            log("✘ 접근성 서비스가 꺼져 있어요. '접근성 설정'에서 '새싹 에이전트 접근성'을 켜줘.");
            toast("접근성을 먼저 켜줘");
            return;
        }
        boolean ok = back ? s.goBack() : s.goHome();
        log((ok ? "✔ " : "✘ ") + (back ? "뒤로" : "홈") + " 동작 " + (ok ? "실행" : "실패"));
    }

    private void readScreen() {
        AgentAccessibilityService s = AgentAccessibilityService.instance;
        if (s == null) {
            log("✘ 접근성 서비스가 꺼져 있어요. '접근성 설정'에서 켜줘.");
            toast("접근성을 먼저 켜줘");
            return;
        }
        String text = s.readScreenText();
        if (text == null || text.trim().isEmpty()) {
            log("화면에서 읽을 텍스트가 없어요.");
        } else {
            log("— 화면 텍스트 —\n" + text);
        }
    }


    private static final String UPDATE_JSON_URL =
            "https://raw.githubusercontent.com/exeiiii/saessak-agent/main/version.json";

    private String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(30000);
        c.setRequestProperty("Cache-Control", "no-cache");
        int code = c.getResponseCode();
        if (code != 200) throw new Exception("HTTP " + code);
        try (InputStream in = c.getInputStream();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192]; int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return out.toString("UTF-8");
        }
    }

    private void checkUpdate() {
        log("업데이트 확인 중…");
        new Thread(() -> {
            try {
                JSONObject j = new JSONObject(httpGet(UPDATE_JSON_URL));
                int remoteCode = j.getInt("versionCode");
                String remoteName = j.optString("versionName", "");
                String apkUrl = j.getString("apk_url");
                String notes = j.optString("notes", "");
                String sha = j.optString("sha256", "");
                int localCode = getPackageManager()
                        .getPackageInfo(getPackageName(), 0).versionCode;
                runOnUiThread(() -> {
                    if (remoteCode <= localCode) {
                        log("최신 버전이에요 (v" + remoteName + ").");
                        toast("최신 버전이에요");
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("새 버전 v" + remoteName)
                                .setMessage(notes.isEmpty() ? "업데이트를 받을까요?" : notes)
                                .setPositiveButton("업데이트", (d, w) -> downloadUpdate(apkUrl, sha))
                                .setNegativeButton("나중에", null)
                                .show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    log("업데이트 확인 실패: " + e.getMessage());
                    toast("업데이트 확인 실패");
                });
            }
        }).start();
    }

    private void downloadUpdate(String apkUrl, String expectedSha) {
        log("업데이트 다운로드 중…");
        new Thread(() -> {
            try {
                String b64 = httpGet(apkUrl).replaceAll("\\s", "");
                byte[] apk = Base64.decode(b64, Base64.DEFAULT);
                if (!expectedSha.isEmpty()) {
                    MessageDigest md = MessageDigest.getInstance("SHA-256");
                    StringBuilder hex = new StringBuilder();
                    for (byte b : md.digest(apk)) hex.append(String.format("%02x", b));
                    if (!hex.toString().equalsIgnoreCase(expectedSha))
                        throw new Exception("파일 검증 실패(SHA-256 불일치)");
                }
                File f = new File(SharedFileProvider.sharedDir(this), "saessak-update.apk");
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(apk); }
                runOnUiThread(() -> installUpdate(f));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    log("업데이트 다운로드 실패: " + e.getMessage());
                    toast("업데이트 다운로드 실패");
                });
            }
        }).start();
    }

    private void installUpdate(File apkFile) {
        if (Build.VERSION.SDK_INT >= 26
                && !getPackageManager().canRequestPackageInstalls()) {
            log("설치 허용이 필요해요. 설정에서 '이 앱 허용'을 켜고 다시 눌러줘.");
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }
        Uri uri = SharedFileProvider.uriForFile(this, apkFile);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        i.setClipData(ClipData.newRawUri("apk", uri));
        try {
            startActivity(i);
            log("설치 화면을 열었어요. '업데이트'를 눌러줘.");
        } catch (Exception e) {
            log("설치 화면 열기 실패: " + e.getMessage());
        }
    }

    private void showLicense() {
        String msg = "새싹 에이전트 v1.2\n\n"
                + "이 앱은 직접 작성한 코드로 만들었고, 실행 백엔드로 오픈소스 DroidPod 연동을 권장합니다.\n\n"
                + "• DroidPod — MIT License © HyunSeob\n"
                + "  https://github.com/HyunSeob/droidpod\n"
                + "• 3D 생명체 원본 Critter — Blender Studio / Blender Foundation, CC BY 4.0\n"
                + "  https://www.blender.org/\n"
                + "• Eigen, Public Suffix List — Mozilla Public License 2.0\n\n"
                + "이 앱은 비밀번호·인증번호를 입력받지 않으며, 결제·삭제를 자동 실행하지 않습니다. "
                + "게시는 공유 대상 앱에서 사용자가 확정합니다.";
        new AlertDialog.Builder(this)
                .setTitle("오픈소스·라이선스 고지")
                .setMessage(msg)
                .setPositiveButton("확인", null)
                .show();
    }
}
