package vn.edu.dlu.ctk47c.engmastery.data.model;

import java.util.List;
// Định nghĩa cấu trúc bài học
public class Lesson {
    private String id;       // Firestore document ID (set thủ công, @Exclude bên dưới)
    private String lessonId; // "1" | "2" | "3" | "Test" — dùng để query questions
    private String title;
    private String description;
    private String content;
    private String subjectId; // "grammar" | "vocabulary" | "reading" | "writing" | "listening"
    private int order;
    private String imageUrl;
    private List<String> examples;
    private boolean hasQuiz;

    public Lesson() {}

    public Lesson(String id, String title, String description, String content,
                  String subjectId, int order) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.content = content;
        this.subjectId = subjectId;
        this.order = order;
    }

    @com.google.firebase.firestore.Exclude
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getLessonId() { return lessonId; }
    public void setLessonId(String lessonId) { this.lessonId = lessonId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }

    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public List<String> getExamples() { return examples; }
    public void setExamples(List<String> examples) { this.examples = examples; }

    public boolean isHasQuiz() { return hasQuiz; }
    public void setHasQuiz(boolean hasQuiz) { this.hasQuiz = hasQuiz; }
}
