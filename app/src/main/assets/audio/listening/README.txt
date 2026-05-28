EngMastery — Local Audio Folder
================================

Copy 4 file mp3 dưới đây vào CHÍNH thư mục này:

  lis_phone_message.mp3      ← Bài 1: Phone Message
  lis_staff_briefing.mp3     ← Bài 2: Staff Briefing
  lis_birthday.mp3           ← Bài 3: Birthday Party Invitation
  lis_project_meeting.mp3    ← Bài Test: Project Meeting Discussion

Sau khi copy, chạy:
  cd seed
  py update_audio.py    (hoặc: python update_audio.py)
  node seed.js

Audio sẽ được đóng gói trực tiếp vào APK (đường dẫn trong data.json là tương đối,
app sẽ tự mở từ assets/).
