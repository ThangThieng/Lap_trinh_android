package vn.edu.dlu.ctk47c.engmastery.data.local;

import android.graphics.Color;
import java.util.ArrayList;
import java.util.List;
import vn.edu.dlu.ctk47c.engmastery.R;
import vn.edu.dlu.ctk47c.engmastery.data.model.Subject;

public class SubjectDataSource {

    public static final String[] IDS = {
            "reading", "writing", "vocabulary", "grammar", "listening", "speaking"
    };
    public static final String[] NAMES = {
            "Reading", "Writing", "Vocabulary", "Grammar", "Listening", "Speaking"
    };
    public static final int[] ICONS = {
            R.drawable.reading, R.drawable.writing, R.drawable.vocabulary,
            R.drawable.grammar, R.drawable.listening, R.drawable.speaking
    };
    public static final int[] COLORS = {
            Color.parseColor("#F44336"),
            Color.parseColor("#9C27B0"),
            Color.parseColor("#3F51B5"),
            Color.parseColor("#FF9800"),
            Color.parseColor("#00BCD4"),
            Color.parseColor("#4CAF50")
    };

    public static List<Subject> getSubjects() {
        List<Subject> subjects = new ArrayList<>();
        for (int i = 0; i < IDS.length; i++) {
            subjects.add(new Subject(IDS[i], NAMES[i], ICONS[i], COLORS[i]));
        }
        return subjects;
    }
}
