# EngMastery — Hướng dẫn thêm audio cho Listening

Hiện tại 4 bài Listening (`LIS001…LIS015` + `LIST001…LIST010`) chưa có file audio thực
trên Firestore (cột `audio_url` trong Excel để trống). App sẽ hiện thông báo
"Audio chưa được upload" trong câu Listening. Để bài Listening có thể nghe được,
anh cần upload file audio lên Firebase Storage rồi gán URL vào `data.json`.

## Bước 1 — Chuẩn bị 4 file audio

Mỗi bài Listening cần 1 file audio (mp3/m4a/ogg). Đặt tên theo passageId trong data:

| Bài (lessonId) | Topic                       | Tên file đề xuất       |
|----------------|-----------------------------|------------------------|
| 1              | Phone Message               | `lis_phone_message.mp3`|
| 2              | Staff Briefing              | `lis_staff_briefing.mp3`|
| 3              | Birthday Party Invitation   | `lis_birthday.mp3`     |
| Test           | Project Meeting             | `lis_project_meeting.mp3`|

Anh có thể:
- Thu âm bản thân (chỉ cần đọc transcript có sẵn trong Excel hoặc tự viết).
- Dùng TTS online (Google TTS, NaturalReader, ElevenLabs) → tải về mp3.
- Hoặc lấy file audio listening sẵn từ TOEIC/IELTS sample (lưu ý copyright).

## Bước 2 — Upload lên Firebase Storage

1. Mở https://console.firebase.google.com → project `engmastery-1d227` → **Storage**.
2. Nếu chưa bật Storage, bấm **Get started** → chấp nhận rules mặc định
   (đã đủ cho dev, đọc public).
3. Tạo folder `audio/listening/`.
4. Upload 4 file mp3 vào folder.
5. Click từng file → tab **File location** → copy **Access token URL**
   (URL dạng `https://firebasestorage.googleapis.com/v0/b/.../o/audio%2Flistening%2Flis_phone_message.mp3?alt=media&token=...`).

## Bước 3 — Gán URL vào `seed/data.json`

Mở `seed/data.json`, tìm các question Listening và thêm/sửa field `audioUrl`:

```jsonc
{
  "questionId": "LIS001",
  "skill": "listening",
  "lessonId": "1",
  "audioUrl": "https://firebasestorage.googleapis.com/.../lis_phone_message.mp3?alt=media&token=xxx",
  ...
}
```

Tất cả 5 câu `LIS001…LIS005` dùng chung 1 URL của bài Phone Message.
Tương tự cho `LIS006-LIS010` (Staff Briefing), `LIS011-LIS015` (Birthday Party),
`LIST001-LIST010` (Project Meeting).

**Tip nhanh** — không cần edit từng câu thủ công, dùng find-and-replace trong `data.json`:
```
"lessonId": "1",
"audioUrl": "",
```
chỉ trong các record listening, thay bằng URL tương ứng. Hoặc dùng script Python
`update_audio.py` mẫu bên dưới.

```python
# seed/update_audio.py — chỉnh URL audio rồi chạy `py update_audio.py`
import json
AUDIO_URLS = {
    "1":    "https://firebasestorage.googleapis.com/.../lis_phone_message.mp3?alt=media&token=...",
    "2":    "https://firebasestorage.googleapis.com/.../lis_staff_briefing.mp3?alt=media&token=...",
    "3":    "https://firebasestorage.googleapis.com/.../lis_birthday.mp3?alt=media&token=...",
    "Test": "https://firebasestorage.googleapis.com/.../lis_project_meeting.mp3?alt=media&token=...",
}
path = 'data.json'
d = json.load(open(path, encoding='utf-8'))
for q in d['questions']:
    if q.get('skill') == 'listening':
        url = AUDIO_URLS.get(q.get('lessonId'))
        if url:
            q['audioUrl'] = url
json.dump(d, open(path, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
print('Done')
```

## Bước 4 — Re-seed Firestore

```
cd seed
node seed.js
```

## Bước 5 — Test

Mở app → Listening → Lesson 1 → button **▶ Play** sẽ load audio.
- Nếu báo "Audio unavailable" → check Storage URL có public read không
  (Storage Rules: `allow read: if true;`).
- Nếu app crash khi play → URL không phải direct media link
  (phải có `?alt=media&token=...` hoặc đuôi `.mp3` rõ ràng).

## Bonus — Audio rules trên Storage (production)

Mở **Storage → Rules**:
```
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    match /audio/{allPaths=**} {
      allow read: if true;       // public read
      allow write: if false;     // chỉ admin upload qua console
    }
  }
}
```
