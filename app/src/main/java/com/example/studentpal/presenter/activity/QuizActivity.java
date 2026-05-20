package com.example.studentpal.presenter.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.studentpal.BuildConfig;
import com.example.studentpal.R;
import com.example.studentpal.data.LocalQuizBank;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.example.studentpal.presenter.activity.AvatarManager;
import com.example.studentpal.util.ProgressLogHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class QuizActivity extends AppCompatActivity {

    private static final String BASE_URL =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent";
    private static final MediaType JSON_MT = MediaType.parse("application/json");
    private static final Gson GSON = new Gson();
    private static final int TOTAL = 6;
    private static final int PASS  = 4;

    // ── Data model (public so LocalQuizBank can reference if needed) ──────
    public static class QuizQuestion {
        public String type;
        public String question;
        public List<String> options;
        public int correctIndex;
        public String explanation;

        static QuizQuestion from(LocalQuizBank.Question q) {
            QuizQuestion qq = new QuizQuestion();
            qq.type = q.type; qq.question = q.question;
            qq.options = q.options; qq.correctIndex = q.correctIndex;
            qq.explanation = q.explanation;
            return qq;
        }
    }

    // Extras
    private String courseTitle, courseId, stepTitle, stepDifficulty;
    private int    stepIndex;

    // State
    private List<QuizQuestion> questions = new ArrayList<>();
    private int  qIdx = 0, score = 0, selIdx = -1;
    private boolean answered = false;
    private final List<QuizQuestion> wrongQs   = new ArrayList<>();
    private final List<Integer>      wrongSel   = new ArrayList<>();
    private final List<MaterialButton> mcBtns   = new ArrayList<>();

    // Screens
    private View loadingScreen, errorScreen, questionScreen, resultScreen;

    // Question-screen views
    private TextView   courseLbl, stepLbl, counter, questionTv, typePill, feedbackTv, explanTv;
    private Chip       diffBadge;
    private LinearLayout dotsRow, tfCont, mcCont;
    private MaterialButton btnT, btnF, ansBtn, nextBtn;
    private View       explCard;

    // Result-screen views
    private TextView   resEmoji, resScore, resMsg, wrongTitle;
    private LinearLayout wrongList;
    private MaterialButton resAction, retryNew;

    private final List<View> dots = new ArrayList<>();
    private final OkHttpClient http = new OkHttpClient();

    // ── Lifecycle ─────────────────────────────────────────────────────────

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        courseTitle    = getIntent().getStringExtra("courseTitle");
        courseId       = getIntent().getStringExtra("courseId");
        stepTitle      = getIntent().getStringExtra("stepTitle");
        stepDifficulty = getIntent().getStringExtra("stepDifficulty");
        stepIndex      = getIntent().getIntExtra("stepIndex", 0);
        if (courseId == null || courseId.isEmpty())
            courseId = courseTitle != null ? courseTitle.replaceAll("\\s+","_").toLowerCase() : "course";

        bindViews();
        show(Screen.LOADING);
        loadQuiz();
    }

    // ── Load strategy: local → Firestore cache → Gemini ──────────────────

    private void loadQuiz() {
        // 1. Try exact courseId:stepIndex lookup first (best match), then keyword fallback
        List<LocalQuizBank.Question> local =
                LocalQuizBank.getFor(courseId, stepIndex, stepTitle, null);
        if (local != null && local.size() >= TOTAL) {
            List<QuizQuestion> qs = new ArrayList<>();
            for (LocalQuizBank.Question q : local) qs.add(QuizQuestion.from(q));
            startQuiz(qs);
            return;
        }
        // 2. Check Firestore cache, then Gemini
        tryFirestore();
    }

    private void tryFirestore() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { fetchGemini(false); return; }
        FirebaseFirestore.getInstance()
            .collection("users").document(user.getUid())
            .collection("quizAttempts").document(fsDocId())
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists() && doc.contains("questionsJson")) {
                    try {
                        Type t = new TypeToken<List<QuizQuestion>>(){}.getType();
                        List<QuizQuestion> cached = GSON.fromJson(doc.getString("questionsJson"), t);
                        if (cached != null && cached.size() == TOTAL) { startQuiz(cached); return; }
                    } catch (Exception ignored) {}
                }
                fetchGemini(false);
            })
            .addOnFailureListener(e -> fetchGemini(false));
    }

    private void saveToFirestore(List<QuizQuestion> qs) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        Map<String,Object> d = new HashMap<>();
        d.put("questionsJson", GSON.toJson(qs));
        d.put("stepIndex", stepIndex); d.put("courseId", courseId);
        FirebaseFirestore.getInstance()
            .collection("users").document(user.getUid())
            .collection("quizAttempts").document(fsDocId())
            .set(d, SetOptions.merge());
    }

    private void clearFirestore() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        FirebaseFirestore.getInstance()
            .collection("users").document(user.getUid())
            .collection("quizAttempts").document(fsDocId()).delete();
    }

    private String fsDocId() { return courseId + "_" + stepIndex; }

    private void saveQuizPassedResult() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        Map<String, Object> m = new HashMap<>();
        m.put("passed", true);
        m.put("passedAt", FieldValue.serverTimestamp());
        m.put("score", score);
        m.put("courseId", courseId);
        m.put("stepIndex", stepIndex);
        FirebaseFirestore.getInstance()
                .collection("users").document(user.getUid())
                .collection("quizAttempts").document(fsDocId())
                .set(m, SetOptions.merge());
    }

    // ── Gemini ────────────────────────────────────────────────────────────

    private void fetchGemini(boolean forceNew) {
        show(Screen.LOADING);
        if (forceNew) clearFirestore();
        String key = BuildConfig.GEMINI_API_KEY;
        if (key == null || key.trim().isEmpty()) { startQuiz(buildFallback()); return; }

        String diff = stepDifficulty != null ? stepDifficulty : "BEGINNER";
        String prompt = "Generate a quiz for a student studying: '" + stepTitle
            + "' in the course '" + courseTitle + "'. Difficulty: " + diff + ".\n"
            + "Return ONLY a valid JSON array of exactly 6 question objects.\n"
            + "First 3: type 'true_false', fields: question, type, correctIndex(0=True/1=False), explanation.\n"
            + "Last 3: type 'multiple_choice', fields: question, type, options(4 strings, no A/B/C/D prefix), correctIndex(0-3), explanation.\n"
            + "No markdown, no text outside the JSON array.";

        JsonObject part = new JsonObject(); part.addProperty("text", prompt);
        JsonArray parts = new JsonArray(); parts.add(part);
        JsonObject content = new JsonObject(); content.add("parts", parts);
        JsonArray contents = new JsonArray(); contents.add(content);
        JsonObject body = new JsonObject(); body.add("contents", contents);

        http.newCall(new Request.Builder()
            .url(BASE_URL + "?key=" + key.trim())
            .post(RequestBody.create(body.toString(), JSON_MT)).build())
            .enqueue(new Callback() {
                @Override public void onFailure(Call c, IOException e) {
                    runOnUiThread(() -> startQuiz(buildFallback()));
                }
                @Override public void onResponse(Call c, Response r) throws IOException {
                    try (Response resp = r) {
                        String rb = resp.body() != null ? resp.body().string() : "";
                        List<QuizQuestion> qs = parseGemini(rb);
                        if (qs == null || qs.size() < TOTAL) qs = buildFallback();
                        final List<QuizQuestion> fqs = qs;
                        runOnUiThread(() -> { saveToFirestore(fqs); startQuiz(fqs); });
                    }
                }
            });
    }

    private List<QuizQuestion> parseGemini(String body) {
        try {
            String text = JsonParser.parseString(body).getAsJsonObject()
                .getAsJsonArray("candidates").get(0).getAsJsonObject()
                .getAsJsonObject("content").getAsJsonArray("parts")
                .get(0).getAsJsonObject().get("text").getAsString().trim();
            if (text.startsWith("```"))
                text = text.replaceFirst("^```(?:json)?\\s*","").replaceFirst("\\s*```$","");
            Type t = new TypeToken<List<QuizQuestion>>(){}.getType();
            return GSON.fromJson(text, t);
        } catch (Exception e) { return null; }
    }

    // ── Quiz flow ─────────────────────────────────────────────────────────

    private void startQuiz(List<QuizQuestion> qs) {
        questions = qs; qIdx = 0; score = 0;
        wrongQs.clear(); wrongSel.clear();
        buildDots();
        show(Screen.QUESTION);
        renderQ();
    }

    private void renderQ() {
        if (qIdx >= questions.size()) { showResults(); return; }
        QuizQuestion q = questions.get(qIdx);
        answered = false; selIdx = -1;
        counter.setText("Question " + (qIdx+1) + " of " + TOTAL);
        questionTv.setText(q.question);
        updateDots();

        boolean isTF = "true_false".equals(q.type);
        typePill.setText(isTF ? "TRUE / FALSE" : "MULTIPLE CHOICE");
        tfCont.setVisibility(isTF ? View.VISIBLE : View.GONE);
        mcCont.setVisibility(isTF ? View.GONE : View.VISIBLE);

        if (isTF) resetTF(); else buildMC(q);
        ansBtn.setEnabled(false);
        ansBtn.setVisibility(View.VISIBLE);
        explCard.setVisibility(View.GONE);
        nextBtn.setVisibility(View.GONE);
    }

    private void resetTF() {
        styleBtn(btnT, false, false, false);
        styleBtn(btnF, false, false, false);
        btnT.setEnabled(true); btnF.setEnabled(true);
    }

    private void selectTF(int idx) {
        if (answered) return;
        selIdx = idx;
        styleBtn(btnT, idx==0, false, false);
        styleBtn(btnF, idx==1, false, false);
        ansBtn.setEnabled(true);
    }

    private void buildMC(QuizQuestion q) {
        mcCont.removeAllViews(); mcBtns.clear();
        String[] pre = {"A","B","C","D"};
        List<String> opts = q.options != null ? q.options : new ArrayList<>();
        for (int i = 0; i < opts.size(); i++) {
            MaterialButton btn = new MaterialButton(this, null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
            lp.bottomMargin = dp(10); btn.setLayoutParams(lp);
            btn.setText(pre[i] + ".  " + opts.get(i));
            btn.setTextColor(getColor(R.color.home_text_primary));
            btn.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            btn.setPadding(dp(16),0,dp(16),0);
            btn.setStrokeColor(android.content.res.ColorStateList.valueOf(getColor(R.color.auth_input_stroke)));
            btn.setStrokeWidth(dp(1));
            btn.setCornerRadius(dp(14));
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(R.color.home_card_bg)));
            final int idx = i; btn.setOnClickListener(v -> selectMC(idx));
            mcCont.addView(btn); mcBtns.add(btn);
        }
    }

    private void selectMC(int idx) {
        if (answered) return;
        selIdx = idx;
        for (int i = 0; i < mcBtns.size(); i++) styleBtn(mcBtns.get(i), i==idx, false, false);
        ansBtn.setEnabled(true);
    }

    private void submitAnswer() {
        if (answered || selIdx < 0) return;
        answered = true;
        QuizQuestion q = questions.get(qIdx);
        boolean ok = selIdx == q.correctIndex;
        if (ok) score++;
        else { wrongQs.add(q); wrongSel.add(selIdx); }

        if ("true_false".equals(q.type)) {
            styleBtn(btnT, false, q.correctIndex==0, selIdx==0 && !ok);
            styleBtn(btnF, false, q.correctIndex==1, selIdx==1 && !ok);
            btnT.setEnabled(false); btnF.setEnabled(false);
        } else {
            for (int i=0; i<mcBtns.size(); i++) {
                styleBtn(mcBtns.get(i), false, i==q.correctIndex, i==selIdx && !ok);
                mcBtns.get(i).setEnabled(false);
            }
        }

        feedbackTv.setText(ok ? "✓  Correct!" : "✗  Incorrect");
        feedbackTv.setTextColor(ok ? getColor(R.color.diff_beginner) : getColor(R.color.auth_error));
        explanTv.setText(q.explanation != null ? q.explanation : "");
        explCard.setVisibility(View.VISIBLE);
        ansBtn.setVisibility(View.GONE);
        nextBtn.setText(qIdx == TOTAL-1 ? "See results →" : "Next question →");
        nextBtn.setVisibility(View.VISIBLE);
        updateDots();
    }

    private void nextQ() {
        qIdx++;
        if (qIdx >= TOTAL) { showResults(); return; }
        renderQ();
    }

    // ── Results ───────────────────────────────────────────────────────────

    private void showResults() {
        show(Screen.RESULT);
        boolean pass = score >= PASS;
        if (pass) {
            saveQuizPassedResult();
            ProgressLogHelper.markActiveToday();
            AvatarManager.getInstance().setMood(AvatarManager.Mood.HAPPY);
            com.example.studentpal.AvatarSpeechManager.speak(this, "Great job! You nailed it!");
        } else {
            AvatarManager.getInstance().setMood(AvatarManager.Mood.SAD);
            com.example.studentpal.AvatarSpeechManager.speak(this,
                    "Don't give up! Review the material and try again.");
        }
        resEmoji.setText(pass ? "🎉" : "😔");
        resScore.setText(score + " / " + TOTAL);
        resScore.setTextColor(pass ? getColor(R.color.diff_beginner) : getColor(R.color.auth_error));
        resMsg.setText(pass ? "You passed! Step unlocked 🔓" : "Not quite — give it another shot");
        resMsg.setTextColor(pass ? getColor(R.color.diff_beginner) : getColor(R.color.auth_error));

        if (pass) {
            wrongTitle.setVisibility(View.GONE); wrongList.setVisibility(View.GONE);
            retryNew.setVisibility(View.GONE);
            resAction.setText("Continue →");
            resAction.setOnClickListener(v -> {
                Intent i = new Intent(); i.putExtra("stepIndex", stepIndex);
                setResult(RESULT_OK, i); finish();
            });
        } else {
            buildWrongList();
            retryNew.setVisibility(View.VISIBLE);
            retryNew.setOnClickListener(v -> fetchGemini(true));
            resAction.setText("Back to course");
            resAction.setOnClickListener(v -> { setResult(RESULT_CANCELED); finish(); });
        }
    }

    private void buildWrongList() {
        if (wrongQs.isEmpty()) return;
        wrongTitle.setVisibility(View.VISIBLE); wrongList.setVisibility(View.VISIBLE);
        wrongList.removeAllViews();
        String[] pre = {"A","B","C","D"};
        for (int i=0; i<wrongQs.size(); i++) {
            QuizQuestion wq = wrongQs.get(i); int uAns = wrongSel.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(14); row.setLayoutParams(lp);
            row.setBackgroundColor(Color.parseColor("#FFF3F3"));
            row.setPadding(dp(14), dp(12), dp(14), dp(12));

            TextView qv = new TextView(this);
            qv.setText(wq.question); qv.setTextSize(13);
            qv.setTextColor(getColor(R.color.home_text_primary)); row.addView(qv);

            String uLabel = "true_false".equals(wq.type) ? (uAns==0?"True":"False")
                : (wq.options!=null && uAns<wq.options.size() ? pre[uAns]+". "+wq.options.get(uAns) : "?");
            TextView ua = new TextView(this);
            ua.setText("Your answer: " + uLabel); ua.setTextSize(12);
            ua.setTextColor(getColor(R.color.auth_error)); row.addView(ua);

            String cLabel = "true_false".equals(wq.type) ? (wq.correctIndex==0?"True":"False")
                : (wq.options!=null && wq.correctIndex<wq.options.size()
                    ? pre[wq.correctIndex]+". "+wq.options.get(wq.correctIndex) : "?");
            TextView ca = new TextView(this);
            ca.setText("Correct: " + cLabel); ca.setTextSize(12);
            ca.setTextColor(getColor(R.color.diff_beginner)); row.addView(ca);
            wrongList.addView(row);
        }
    }

    // ── Dots ──────────────────────────────────────────────────────────────

    private void buildDots() {
        if (dotsRow == null) return;
        dotsRow.removeAllViews(); dots.clear();
        int sz = dp(10), mg = dp(5);
        for (int i=0; i<TOTAL; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
            lp.setMargins(mg,0,mg,0); dot.setLayoutParams(lp);
            dot.setBackgroundColor(Color.parseColor("#E0E0E0"));
            dotsRow.addView(dot); dots.add(dot);
        }
    }

    private void updateDots() {
        for (int i=0; i<dots.size(); i++) {
            if (i < qIdx)      dots.get(i).setBackgroundColor(Color.parseColor("#009688"));
            else if (i == qIdx) dots.get(i).setBackgroundColor(Color.parseColor("#5B4CF5"));
            else               dots.get(i).setBackgroundColor(Color.parseColor("#E0E0E0"));
        }
    }

    // ── Button styling ────────────────────────────────────────────────────

    private void styleBtn(MaterialButton btn, boolean sel, boolean correct, boolean wrong) {
        int bg, stroke, text;
        if (correct)     { bg=Color.parseColor("#E8F5E9"); stroke=getColor(R.color.diff_beginner); text=getColor(R.color.diff_beginner); }
        else if (wrong)  { bg=Color.parseColor("#FFEBEE"); stroke=getColor(R.color.auth_error);    text=getColor(R.color.auth_error); }
        else if (sel)    { bg=Color.parseColor("#EEF0FF"); stroke=getColor(R.color.colorPrimaryNew);text=getColor(R.color.colorPrimaryNew); }
        else             { bg=getColor(R.color.home_card_bg); stroke=getColor(R.color.auth_input_stroke); text=getColor(R.color.home_text_primary); }
        btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bg));
        btn.setStrokeColor(android.content.res.ColorStateList.valueOf(stroke));
        btn.setTextColor(text);
    }

    // ── Screen switching ──────────────────────────────────────────────────

    private enum Screen { LOADING, ERROR, QUESTION, RESULT }

    private void show(Screen s) {
        loadingScreen.setVisibility(s==Screen.LOADING ? View.VISIBLE : View.GONE);
        errorScreen.setVisibility(s==Screen.ERROR ? View.VISIBLE : View.GONE);
        questionScreen.setVisibility(s==Screen.QUESTION ? View.VISIBLE : View.GONE);
        resultScreen.setVisibility(s==Screen.RESULT ? View.VISIBLE : View.GONE);
    }

    // ── View binding ──────────────────────────────────────────────────────

    private void bindViews() {
        loadingScreen  = findViewById(R.id.quizLoadingContainer);
        errorScreen    = findViewById(R.id.quizErrorContainer);
        questionScreen = findViewById(R.id.quizQuestionContainer);
        resultScreen   = findViewById(R.id.quizResultContainer);

        courseLbl  = findViewById(R.id.quizCourseTitleLabel);
        stepLbl    = findViewById(R.id.quizStepLabel);
        counter    = findViewById(R.id.quizQuestionCounter);
        questionTv = findViewById(R.id.quizQuestionText);
        typePill   = findViewById(R.id.quizTypePill);
        feedbackTv = findViewById(R.id.quizFeedbackText);
        explanTv   = findViewById(R.id.quizExplanationText);
        diffBadge  = findViewById(R.id.quizDifficultyBadge);
        dotsRow    = findViewById(R.id.quizDotsRow);
        tfCont     = findViewById(R.id.trueFalseContainer);
        mcCont     = findViewById(R.id.mcOptionsContainer);
        btnT       = findViewById(R.id.btnTrue);
        btnF       = findViewById(R.id.btnFalse);
        ansBtn     = findViewById(R.id.quizAnswerButton);
        nextBtn    = findViewById(R.id.quizNextButton);
        explCard   = findViewById(R.id.explanationCard);

        resEmoji   = findViewById(R.id.resultEmoji);
        resScore   = findViewById(R.id.quizResultScore);
        resMsg     = findViewById(R.id.quizResultMessage);
        wrongTitle = findViewById(R.id.wrongAnswersTitle);
        wrongList  = findViewById(R.id.wrongAnswersList);
        resAction  = findViewById(R.id.quizResultActionButton);
        retryNew   = findViewById(R.id.quizRetryNewButton);

        if (courseLbl != null) courseLbl.setText(courseTitle);
        if (stepLbl   != null) stepLbl.setText("Step " + (stepIndex+1) + " Quiz");
        if (diffBadge != null) {
            diffBadge.setText(stepDifficulty != null ? stepDifficulty : "BEGINNER");
            diffBadge.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(diffColor(stepDifficulty)));
        }
        if (btnT != null) btnT.setOnClickListener(v -> selectTF(0));
        if (btnF != null) btnF.setOnClickListener(v -> selectTF(1));
        if (ansBtn != null) ansBtn.setOnClickListener(v -> submitAnswer());
        if (nextBtn != null) nextBtn.setOnClickListener(v -> nextQ());
        if (findViewById(R.id.quizBackButton) != null)
            findViewById(R.id.quizBackButton).setOnClickListener(v -> finish());
        if (findViewById(R.id.quizRetryButton) != null)
            findViewById(R.id.quizRetryButton).setOnClickListener(v -> fetchGemini(true));
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private int diffColor(String d) {
        if (d==null) return Color.parseColor("#009688");
        switch(d.toUpperCase()) {
            case "INTERMEDIATE": return Color.parseColor("#1A63C2");
            case "ADVANCED":     return Color.parseColor("#FF8F00");
            case "EXPERT":       return Color.parseColor("#E53935");
            default:             return Color.parseColor("#009688");
        }
    }

    private int dp(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private List<QuizQuestion> buildFallback() {
        String topic = stepTitle != null ? stepTitle : "this topic";
        List<QuizQuestion> qs = new ArrayList<>();
        for (int i=0; i<3; i++) {
            QuizQuestion q = new QuizQuestion(); q.type="true_false";
            q.question="Self-check "+(i+1)+": I understand the concepts of '"+topic+"'.";
            q.correctIndex=0; q.explanation="Self-assessment to gauge your readiness."; qs.add(q);
        }
        String[] mcQ = {
            "What is the primary goal when studying '"+topic+"'?",
            "Which approach is most effective for '"+topic+"'?",
            "What skill does '"+topic+"' primarily develop?"
        };
        for (int i=0; i<3; i++) {
            QuizQuestion q = new QuizQuestion(); q.type="multiple_choice";
            q.question=mcQ[i]; q.options=new ArrayList<>();
            q.options.add("Build foundational knowledge"); q.options.add("Memorise without context");
            q.options.add("Skip difficult parts"); q.options.add("Avoid practice");
            q.correctIndex=0; q.explanation="Building foundations is always the right start."; qs.add(q);
        }
        return qs;
    }
}
