package vn.edu.dlu.ctk47c.engmastery.data.model;

import com.google.firebase.firestore.Exclude;
import java.util.List;
import java.util.Map;
// Định nghĩa cấu trúc câu hỏi
/**
 * Model khớp với cấu trúc Firestore collection "questions":
 * {
 *   questionId:    "VOC001",
 *   skill:         "vocabulary",
 *   unitId:        "VOC",
 *   lessonId:      "1",
 *   topic:         "Food & Drink",
 *   questionType:  "multiple_choice",
 *   questionText:  "What does 'delicious' mean?",
 *   options:       [{key:"A",text:"very tasty"}, {key:"B",text:"very bitter"}, ...],
 *   correctAnswer: "A",
 *   explanation:   "..."
 * }
 */
public class QuizQuestion {

    // ── Firestore-mapped fields ──────────────────────────────────────────────
    private String questionId;
    private String skill;
    private String unitId;
    private String lessonId;
    private String topic;
    private String questionType;
    private String questionText;
    private List<Map<String, Object>> options;  // [{key:"A",text:"..."}, ...]
    private String correctAnswer;               // "A" | "B" | "C" | "D"
    private String explanation;

    // Optional fields (Reading / Listening / Writing)
    private String passageId;
    private String passageText;     // Reading passage
    private String audioUrl;        // Listening audio
    private String sampleAnswer;    // Writing sample
    private String wordLimit;       // Writing word range
    private String rubric;          // Writing criteria

    // ── Local-only (không ghi vào Firestore) ────────────────────────────────
    @Exclude private String id; // Firestore document ID (set thủ công sau khi fetch)

    /** Required no-arg constructor for Firestore deserialization */
    public QuizQuestion() {}

    // ─── Getters & Setters ───────────────────────────────────────────────────

    public String getQuestionId()                        { return questionId; }
    public void   setQuestionId(String questionId)       { this.questionId = questionId; }

    public String getSkill()                             { return skill; }
    public void   setSkill(String skill)                 { this.skill = skill; }

    public String getUnitId()                            { return unitId; }
    public void   setUnitId(String unitId)               { this.unitId = unitId; }

    public String getLessonId()                          { return lessonId; }
    public void   setLessonId(String lessonId)           { this.lessonId = lessonId; }

    public String getTopic()                             { return topic; }
    public void   setTopic(String topic)                 { this.topic = topic; }

    public String getQuestionType()                      { return questionType; }
    public void   setQuestionType(String questionType)   { this.questionType = questionType; }

    public String getQuestionText()                      { return questionText; }
    public void   setQuestionText(String questionText)   { this.questionText = questionText; }

    public List<Map<String, Object>> getOptions()                            { return options; }
    public void setOptions(List<Map<String, Object>> options)                { this.options = options; }

    public String getCorrectAnswer()                     { return correctAnswer; }
    public void   setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }

    public String getExplanation()                       { return explanation; }
    public void   setExplanation(String explanation)     { this.explanation = explanation; }

    public String getPassageId()                         { return passageId; }
    public void   setPassageId(String passageId)         { this.passageId = passageId; }

    public String getPassageText()                       { return passageText; }
    public void   setPassageText(String passageText)     { this.passageText = passageText; }

    public String getAudioUrl()                          { return audioUrl; }
    public void   setAudioUrl(String audioUrl)           { this.audioUrl = audioUrl; }

    public String getSampleAnswer()                      { return sampleAnswer; }
    public void   setSampleAnswer(String sampleAnswer)   { this.sampleAnswer = sampleAnswer; }

    public String getWordLimit()                         { return wordLimit; }
    public void   setWordLimit(String wordLimit)         { this.wordLimit = wordLimit; }

    public String getRubric()                            { return rubric; }
    public void   setRubric(String rubric)               { this.rubric = rubric; }

    @Exclude public String getId()                       { return id; }
    public void            setId(String id)              { this.id = id; }

    // ─── Helper methods ──────────────────────────────────────────────────────

    /**
     * Kiểm tra câu trả lời của người dùng có đúng không.
     * - Với multiple_choice: so sánh key "A/B/C/D".
     * - Với writing_prompt: tính là đúng nếu người dùng gõ ít nhất 10 ký tự
     *   (không thể chấm tự động đáp án tự luận).
     */
    @Exclude
    public boolean isCorrect(String selected) {
        if ("writing_prompt".equalsIgnoreCase(questionType)) {
            return selected != null && selected.trim().length() >= 10;
        }
        return correctAnswer != null && correctAnswer.equals(selected);
    }

    /**
     * Lấy text của option theo key ("A", "B", "C", "D").
     * @return text hiển thị, hoặc "" nếu không tìm thấy
     */
    @Exclude
    public String getOptionText(String key) {
        if (options == null) return "";
        for (Map<String, Object> opt : options) {
            Object k = opt.get("key");
            if (key.equals(k)) {
                Object t = opt.get("text");
                return t != null ? String.valueOf(t) : "";
            }
        }
        return "";
    }

    /**
     * Lấy text option theo index (0=A, 1=B, 2=C, 3=D).
     * An toàn: không throw IndexOutOfBounds.
     */
    @Exclude
    public String getOptionTextByIndex(int index) {
        if (options == null || index < 0 || index >= options.size()) return "";
        Object t = options.get(index).get("text");
        return t != null ? String.valueOf(t) : "";
    }

    /**
     * Lấy key option theo index (0→"A", 1→"B", 2→"C", 3→"D").
     */
    @Exclude
    public static String indexToKey(int index) {
        switch (index) {
            case 0: return "A";
            case 1: return "B";
            case 2: return "C";
            case 3: return "D";
            default: return "";
        }
    }

    /**
     * Lấy index theo key ("A"→0, "B"→1, "C"→2, "D"→3).
     * Trả về -1 nếu không hợp lệ.
     */
    @Exclude
    public static int keyToIndex(String key) {
        if (key == null) return -1;
        switch (key) {
            case "A": return 0;
            case "B": return 1;
            case "C": return 2;
            case "D": return 3;
            default:  return -1;
        }
    }
}
