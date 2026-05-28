package vn.edu.dlu.ctk47c.engmastery.util;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import vn.edu.dlu.ctk47c.engmastery.data.model.QuizQuestion;

/**
 * Serialize/deserialize the list of questions + the user's chosen answers so we can
 * pass them through a Bundle (for QuizResult navigation) or persist them in Firestore
 * (so a past attempt in History can be reviewed).
 */
public final class QuestionSnapshotUtil {

    private static final String TAG = "QuestionSnapshotUtil";

    private QuestionSnapshotUtil() {}

    public static String questionsToJson(List<QuizQuestion> questions) {
        if (questions == null) return "[]";
        JSONArray arr = new JSONArray();
        try {
            for (QuizQuestion q : questions) {
                JSONObject o = new JSONObject();
                o.put("questionId",   safe(q.getQuestionId()));
                o.put("skill",        safe(q.getSkill()));
                o.put("unitId",       safe(q.getUnitId()));
                o.put("lessonId",     safe(q.getLessonId()));
                o.put("topic",        safe(q.getTopic()));
                o.put("questionType", safe(q.getQuestionType()));
                o.put("questionText", safe(q.getQuestionText()));
                o.put("correctAnswer",safe(q.getCorrectAnswer()));
                o.put("explanation",  safe(q.getExplanation()));
                o.put("passageText",  safe(q.getPassageText()));
                o.put("audioUrl",     safe(q.getAudioUrl()));
                o.put("sampleAnswer", safe(q.getSampleAnswer()));
                o.put("wordLimit",    safe(q.getWordLimit()));
                o.put("rubric",       safe(q.getRubric()));

                JSONArray opts = new JSONArray();
                if (q.getOptions() != null) {
                    for (Map<String, Object> opt : q.getOptions()) {
                        JSONObject oo = new JSONObject();
                        oo.put("key",  String.valueOf(opt.get("key")));
                        oo.put("text", String.valueOf(opt.get("text")));
                        opts.put(oo);
                    }
                }
                o.put("options", opts);
                arr.put(o);
            }
        } catch (Exception e) {
            Log.e(TAG, "questionsToJson failed", e);
        }
        return arr.toString();
    }

    public static List<QuizQuestion> jsonToQuestions(String json) {
        List<QuizQuestion> out = new ArrayList<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                QuizQuestion q = new QuizQuestion();
                q.setQuestionId(o.optString("questionId", ""));
                q.setSkill(o.optString("skill", ""));
                q.setUnitId(o.optString("unitId", ""));
                q.setLessonId(o.optString("lessonId", ""));
                q.setTopic(o.optString("topic", ""));
                q.setQuestionType(o.optString("questionType", ""));
                q.setQuestionText(o.optString("questionText", ""));
                q.setCorrectAnswer(o.optString("correctAnswer", ""));
                q.setExplanation(o.optString("explanation", ""));
                q.setPassageText(o.optString("passageText", ""));
                q.setAudioUrl(o.optString("audioUrl", ""));
                q.setSampleAnswer(o.optString("sampleAnswer", ""));
                q.setWordLimit(o.optString("wordLimit", ""));
                q.setRubric(o.optString("rubric", ""));

                List<Map<String, Object>> options = new ArrayList<>();
                JSONArray opts = o.optJSONArray("options");
                if (opts != null) {
                    for (int j = 0; j < opts.length(); j++) {
                        JSONObject oo = opts.getJSONObject(j);
                        Map<String, Object> m = new HashMap<>();
                        m.put("key",  oo.optString("key", ""));
                        m.put("text", oo.optString("text", ""));
                        options.add(m);
                    }
                }
                q.setOptions(options);
                out.add(q);
            }
        } catch (Exception e) {
            Log.e(TAG, "jsonToQuestions failed", e);
        }
        return out;
    }

    public static String answersToJson(String[] selectedAnswers) {
        JSONArray arr = new JSONArray();
        if (selectedAnswers != null) {
            for (String a : selectedAnswers) arr.put(a == null ? "" : a);
        }
        return arr.toString();
    }

    public static String[] jsonToAnswers(String json) {
        if (json == null || json.isEmpty()) return new String[0];
        try {
            JSONArray arr = new JSONArray(json);
            String[] out = new String[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                String v = arr.optString(i, "");
                out[i] = v.isEmpty() ? null : v;
            }
            return out;
        } catch (Exception e) {
            Log.e(TAG, "jsonToAnswers failed", e);
            return new String[0];
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
