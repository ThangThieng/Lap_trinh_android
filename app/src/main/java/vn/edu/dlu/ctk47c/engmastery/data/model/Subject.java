package vn.edu.dlu.ctk47c.engmastery.data.model;

import com.google.firebase.firestore.Exclude;
// Định nghĩa cấu trúc chủ để học
public class Subject {
    private String id;
    private String title;
    private String description;
    private String iconUrl;
    private String colorCode;
    private int lessonCount;

    @Exclude private int iconResId;
    @Exclude private int progress;
    @Exclude private int subjectColor;

    public Subject() {
        // Required for Firestore
    }

    public Subject(String id, String title, String description, String iconUrl, String colorCode, int lessonCount) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.iconUrl = iconUrl;
        this.colorCode = colorCode;
        this.lessonCount = lessonCount;
    }

    public Subject(String id, String title, int iconResId, int subjectColor) {
        this.id = id;
        this.title = title;
        this.iconResId = iconResId;
        this.subjectColor = subjectColor;
        this.progress = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getIconUrl() { return iconUrl; }
    public void setIconUrl(String iconUrl) { this.iconUrl = iconUrl; }

    public String getColorCode() { return colorCode; }
    public void setColorCode(String colorCode) { this.colorCode = colorCode; }

    public int getLessonCount() { return lessonCount; }
    public void setLessonCount(int lessonCount) { this.lessonCount = lessonCount; }

    @Exclude public int getIconResId() { return iconResId; }
    public void setIconResId(int iconResId) { this.iconResId = iconResId; }

    @Exclude public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }

    @Exclude public int getSubjectColor() { return subjectColor; }
    public void setSubjectColor(int subjectColor) { this.subjectColor = subjectColor; }
}
