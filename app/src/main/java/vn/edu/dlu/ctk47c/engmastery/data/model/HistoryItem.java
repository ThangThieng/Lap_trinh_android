package vn.edu.dlu.ctk47c.engmastery.data.model;

import com.google.firebase.Timestamp;
// định nghĩa Lịch sử học
public class HistoryItem {
    private String id;
    private String subjectId;
    private String subjectName;
    private String lessonId;
    private String lessonTitle;
    private int score;
    private int correctCount;
    private int totalQuestions;
    private long timeTakenSeconds;
    private Timestamp date;
    private String questionsJson;
    private String selectedAnswersJson;

    public HistoryItem() {}

    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public String getLessonId() { return lessonId; }
    public void setLessonId(String lessonId) { this.lessonId = lessonId; }

    public String getLessonTitle() { return lessonTitle; }
    public void setLessonTitle(String lessonTitle) { this.lessonTitle = lessonTitle; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public int getCorrectCount() { return correctCount; }
    public void setCorrectCount(int correctCount) { this.correctCount = correctCount; }

    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }

    public long getTimeTakenSeconds() { return timeTakenSeconds; }
    public void setTimeTakenSeconds(long timeTakenSeconds) { this.timeTakenSeconds = timeTakenSeconds; }

    public Timestamp getDate() { return date; }
    public void setDate(Timestamp date) { this.date = date; }

    public String getQuestionsJson() { return questionsJson; }
    public void setQuestionsJson(String questionsJson) { this.questionsJson = questionsJson; }

    public String getSelectedAnswersJson() { return selectedAnswersJson; }
    public void setSelectedAnswersJson(String selectedAnswersJson) {
        this.selectedAnswersJson = selectedAnswersJson;
    }

    // Helper: display title như "Grammar Quiz - Present Tense"
    public String getDisplayTitle() {
        String subject = (subjectName != null && !subjectName.isEmpty()) ? subjectName : "Quiz";
        String lesson  = (lessonTitle  != null && !lessonTitle.isEmpty())  ? lessonTitle  : "";
        return lesson.isEmpty() ? subject + " Quiz" : subject + " Quiz - " + lesson;
    }

    // Helper: display score như "8/10"
    public String getScoreDisplay() {
        return correctCount + "/" + totalQuestions;
    }
}
