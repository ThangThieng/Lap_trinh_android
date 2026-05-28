# EngMastery — Hướng dẫn Firestore (Index, Rules, Migration)

Tài liệu này hướng dẫn anh xử lý các vấn đề có thể gặp phải khi dữ liệu được seed lên Firestore.

---

## 1. Vấn đề "tất cả bài đều hiện chung 1 bộ câu hỏi Simple Present"

### Nguyên nhân (đã được sửa)
Trong các phiên bản trước, `QuizViewModel.loadQuestions(...)` rơi vào nhánh fallback
`buildSampleQuestions()` (gồm 5 câu Simple Present cố định) **mỗi khi** Firestore trả về
empty hoặc lỗi. Lý do phổ biến nhất khiến Firestore trả về lỗi là query

```java
.whereEqualTo("skill", skill)
.whereEqualTo("lessonId", lessonId)
.orderBy("questionId", ASCENDING)
```

cần **Composite Index** trên 3 cột `(skill ASC, lessonId ASC, questionId ASC)`.
Nếu index chưa được tạo, Firestore trả về `FAILED_PRECONDITION` và app rơi xuống
fallback → mọi môn / bài đều hiển thị y hệt 5 câu Simple Present.

### Đã sửa
- `QuizRepository.getQuestions` bỏ `orderBy(...)` ở server, sắp xếp `questionId`
  ở phía client. Nhờ vậy query CHỈ cần 2 single-field index (auto-tạo) — không cần
  composite index thủ công.
- Bỏ hoàn toàn `buildSampleQuestions()` trong `QuizViewModel`.
- Khi Firestore trả về 0 câu hoặc lỗi, `QuizTakingFragment` sẽ hiện AlertDialog
  rõ ràng thay vì âm thầm fallback.

→ Sau khi cập nhật code, **không cần tạo composite index thủ công**.

---

## 2. Nếu Logcat vẫn báo cần tạo Index (chỉ khi nào dùng thêm orderBy/range query)

Trong tương lai nếu anh thêm các query phức tạp hơn (vd. lọc theo điểm + sắp xếp
theo ngày), Firestore sẽ in 1 link tạo index ngay trong log. Cách làm:

1. Trong Android Studio, mở Logcat → filter `FIREBASE_DEBUG` hoặc `Firestore`.
2. Tìm dòng lỗi có chứa `https://console.firebase.google.com/...indexes?...`.
3. Click vào link đó → Firebase Console mở sẵn form tạo index → bấm **Create**.
4. Đợi khoảng 2–5 phút cho đến khi status chuyển từ *Building* sang *Enabled*.
5. Mở lại app, bài quiz sẽ load đúng.

### Tạo index thủ công
Vào **Firebase Console → Firestore Database → Indexes → Composite → Add index**:

| Collection ID | Field 1            | Field 2          | Field 3                | Query scope |
|---------------|--------------------|------------------|------------------------|-------------|
| `questions`   | `skill` Ascending  | `lessonId` Asc.  | `questionId` Ascending | Collection  |
| `lessons`     | `subjectId` Asc.   | `order` Asc.     | —                      | Collection  |

(Index thứ 2 cho `lessons` thường đã được dùng — nếu app hiển thị lessons OK thì
đã tự được tạo.)

---

## 3. Migrate / Re-seed dữ liệu

Mỗi khi sửa `seed/data.json`, chạy:

```
cd seed
node seed.js
```

Script tự XÓA toàn bộ document cũ trong `lessons` và `questions` rồi nạp lại — không
sợ trùng dữ liệu cũ. Mỗi lần seed sẽ in ra số document đã xóa và mới thêm.

### Cần biết
- Document ID của `lessons` = `{subjectId}_{lessonId}` (vd. `grammar_1`, `reading_Test`).
- Document ID của `questions` = `{questionId}` (vd. `GRA001`, `REAT012`).
- Field `lessonId` trong mọi document đều là **String** (kể cả "1", "2", "Test").
  Nếu lỡ ghi `lessonId: 1` (number), query sẽ KHÔNG khớp với `whereEqualTo("lessonId", "1")`.

### Kiểm tra trực tiếp trên Console
1. Vào **Firestore Database** → tab **Data**.
2. Mở collection `questions` → bấm filter (icon phễu).
3. Lọc `skill == "grammar"` AND `lessonId == "2"`. Phải thấy đúng 8 câu Past Simple.
4. Lặp lại cho `reading / lessonId=1` (phải có 6 câu về Lan + passage).

Nếu kết quả không khớp, nguyên nhân chắc chắn là **dữ liệu Firestore không đồng bộ với
data.json** → chạy lại `node seed.js`.

---

## 4. Reset history cũ (tuỳ chọn)

Lịch sử cũ (trước khi tính năng review chi tiết được bật) sẽ không có
`questionsJson` / `selectedAnswersJson`. Khi bấm vào, app hiện thông báo
"Bài này không có dữ liệu chi tiết". Để dọn sạch:

1. Vào Firestore → `users/{uid}/history`.
2. Xoá toàn bộ document cũ (hoặc dùng script admin xoá theo điều kiện
   `questionsJson == ""`).

Hoặc bỏ qua — bài mới làm về sau sẽ tự động có đầy đủ snapshot.

---

## 5. Security Rules (production)

File `firestore.rules` đang ở **DEVELOPMENT MODE** (allow read/write all). Khi deploy
production:
1. Comment block "DEVELOPMENT MODE" ở đầu file.
2. Uncomment block "PRODUCTION RULES".
3. Bấm Publish trên Firebase Console.

Lúc đó user phải đăng nhập mới đọc/ghi history của chính họ.
