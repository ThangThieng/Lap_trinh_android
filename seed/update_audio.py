"""
EngMastery — update audio URLs in seed/data.json
=================================================

Gán đường dẫn audio cho tất cả câu hỏi Listening trong data.json theo lessonId.

Chạy:
    cd seed
    py update_audio.py     (hoặc: python update_audio.py)

Sau đó:
    node seed.js           (để push lên Firestore)

Map (lessonId → file audio trong assets/audio/listening/):
    "1"    → lis_phone_message.mp3       (Phone Message)
    "2"    → lis_staff_briefing.mp3      (Staff Briefing)
    "3"    → lis_birthday.mp3            (Birthday Party Invitation)
    "Test" → lis_project_meeting.mp3     (Project Meeting Discussion)

Format URL:
    "/audio/listening/{filename}"
QuizTakingFragment sẽ detect tiền tố "/audio/" và mở file từ assets bundled trong APK
(không phải HTTPS). Nhờ vậy không cần Firebase Storage, không cần Internet để nghe.
"""
import json
import os
import sys

# Bắt buộc print UTF-8 trên Windows (Vietnamese chars)
sys.stdout.reconfigure(encoding='utf-8')

# Map theo lessonId
AUDIO_BY_LESSON = {
    "1":    "/audio/listening/lis_phone_message.mp3",
    "2":    "/audio/listening/lis_staff_briefing.mp3",
    "3":    "/audio/listening/lis_birthday.mp3",
    "Test": "/audio/listening/lis_project_meeting.mp3",
}

HERE      = os.path.dirname(os.path.abspath(__file__))
DATA_PATH = os.path.join(HERE, "data.json")
ASSETS    = os.path.normpath(os.path.join(
    HERE, "..", "app", "src", "main", "assets", "audio", "listening"
))


def main():
    # 1) Sanity check — assets phải có 4 file mp3
    print(f"Checking assets folder: {ASSETS}")
    missing = []
    for path in AUDIO_BY_LESSON.values():
        fname = os.path.basename(path)
        if not os.path.exists(os.path.join(ASSETS, fname)):
            missing.append(fname)
    if missing:
        print("WARNING: missing audio files in assets folder:")
        for f in missing:
            print(f"  - {f}")
        print("→ Hãy copy file mp3 vào assets/audio/listening/ trước khi build APK.")
        print("  (Script vẫn cập nhật data.json bình thường.)")
    else:
        print("OK — 4 file mp3 đã có trong assets.")

    # 2) Đọc data.json
    print(f"\nReading: {DATA_PATH}")
    with open(DATA_PATH, "r", encoding="utf-8") as f:
        data = json.load(f)

    questions = data.get("questions", [])
    listening_qs = [q for q in questions if q.get("skill") == "listening"]
    print(f"Found {len(listening_qs)} listening question(s).")

    # 3) Cập nhật audioUrl theo lessonId
    updated, skipped = 0, 0
    breakdown = {}
    for q in listening_qs:
        lid = q.get("lessonId", "")
        url = AUDIO_BY_LESSON.get(lid)
        if url is None:
            skipped += 1
            continue
        q["audioUrl"] = url
        breakdown[lid] = breakdown.get(lid, 0) + 1
        updated += 1

    # 4) Ghi lại data.json (giữ Unicode + indent 2)
    with open(DATA_PATH, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

    print(f"\nUpdated audioUrl for {updated} questions.")
    for lid, count in sorted(breakdown.items()):
        print(f"  lessonId={lid!r:8} → {count} câu  ({AUDIO_BY_LESSON[lid]})")
    if skipped:
        print(f"  (Skipped {skipped} câu có lessonId không khớp map.)")

    print("\nDone. Next step: cd seed && node seed.js")


if __name__ == "__main__":
    main()
