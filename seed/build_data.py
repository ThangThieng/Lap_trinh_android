"""
Build seed/data.json from the 5 Excel files (GRAM, Vocab, REA, LIS, WRI).
"""
import sys
sys.stdout.reconfigure(encoding='utf-8')
"""
- Keeps speaking lessons/questions intact (no Excel source for it).
- Normalizes lessonId to string ("1","2","3","Test").
- For Reading: copies passage_text down to subsequent rows that share the same passage_id.
- For Listening: copies audio_url down similarly.
- For Writing prompts: stores sampleAnswer, wordLimit, rubric.
"""
import openpyxl
import json
import os

BASE = 'D:/Downloads/file nghien cuu/New folder/'
OUT  = 'D:/Downloads/Your Couses/EngMastery/EngMastery/seed/data.json'

def read_xlsx(path):
    wb = openpyxl.load_workbook(path, data_only=True)
    ws = wb['Sheet1']
    rows = []
    for r in range(1, ws.max_row + 1):
        row = [ws.cell(row=r, column=c).value for c in range(1, ws.max_column + 1)]
        if any(v is not None and str(v).strip() != '' for v in row):
            rows.append(row)
    return rows

def normalize_lesson_id(v):
    if v is None:
        return ""
    if isinstance(v, (int, float)):
        return str(int(v))
    return str(v).strip()

def build_options(a, b, c, d):
    """Convert option_a..d cells (which may be int/time) to text and produce list of {key,text}."""
    raw = [a, b, c, d]
    keys = ['A', 'B', 'C', 'D']
    out = []
    for k, t in zip(keys, raw):
        if t is None:
            text = ""
        elif hasattr(t, 'strftime'):  # datetime.time
            text = t.strftime('%H:%M')
        else:
            text = str(t)
        out.append({"key": k, "text": text})
    return out

def parse_questions_sheet(rows, has_passage=False, has_audio=False, is_writing=False):
    """
    Generic parser. Returns list of question dicts.
    - rows: 2D list (only non-empty rows)
    - has_passage: True for Reading (extra passage_id, passage_text columns)
    - has_audio: True for Listening (audio_url column)
    - is_writing: True for Writing prompts
    """
    out = []
    if is_writing:
        # Writing columns: question_id, skill, unit_id, lesson_id, topic, question_type,
        # question_text, word_limit, rubric, sample_answer, note
        import re
        for row in rows:
            if not row or row[0] is None:
                continue
            qid = str(row[0]).strip()
            # Accept only IDs like WRI001 / WRIT001 (letters then digits, no spaces).
            if not re.fullmatch(r'WRI(T)?\d+', qid):
                continue
            out.append({
                "questionId":   qid,
                "skill":        row[1] if row[1] else "writing",
                "unitId":       row[2] if row[2] else "WRI",
                "lessonId":     normalize_lesson_id(row[3]),
                "topic":        row[4] or "",
                "questionType": row[5] or "writing_prompt",
                "questionText": row[6] or "",
                "options":      [],
                "correctAnswer":"",
                "explanation":  "",
                "wordLimit":    str(row[7]) if row[7] is not None else "",
                "rubric":       row[8] or "",
                "sampleAnswer": row[9] or "",
            })
        return out

    last_passage_id = None
    last_passage_text = ""
    last_audio_url = ""
    valid_prefixes = ("GRA", "VOC", "REA", "LIS", "WRI", "SPE",
                      "GRAT", "VOCT", "REAT", "LIST", "WRIT")

    for row in rows:
        if not row or row[0] is None:
            continue
        qid = str(row[0]).strip()
        if not qid or qid == 'question_id':
            continue
        # Skip header/section rows. Only accept ASCII codes like "GRA001", "REAT012", etc.
        if not (qid.isascii() and qid.upper().startswith(valid_prefixes)):
            continue
        # Must contain a digit
        if not any(ch.isdigit() for ch in qid):
            continue

        if has_passage:
            # cols: question_id, skill, unit_id, lesson_id, topic, passage_id, passage_text,
            # question_type, question_text, option_a, option_b, option_c, option_d,
            # correct_answer, explanation
            passage_id = row[5]
            passage_text = row[6] or ""
            if passage_text and passage_text.strip():
                last_passage_id = passage_id
                last_passage_text = passage_text
            elif passage_id == last_passage_id:
                passage_text = last_passage_text

            q = {
                "questionId":   qid,
                "skill":        row[1] or "reading",
                "unitId":       row[2] or "REA",
                "lessonId":     normalize_lesson_id(row[3]),
                "topic":        row[4] or "",
                "passageId":    str(passage_id) if passage_id else "",
                "passageText":  passage_text,
                "questionType": row[7] or "multiple_choice",
                "questionText": row[8] or "",
                "options":      build_options(row[9], row[10], row[11], row[12]),
                "correctAnswer":(row[13] or "").strip() if row[13] else "",
                "explanation":  row[14] or "",
            }
            out.append(q)

        elif has_audio:
            # cols: question_id, skill, unit_id, lesson_id, topic, passage_id, audio_url,
            # question_type, question_text, option_a, option_b, option_c, option_d,
            # correct_answer, explanation
            passage_id = row[5]
            audio_url = row[6] or ""
            if audio_url:
                last_audio_url = audio_url
                last_passage_id = passage_id
            elif passage_id == last_passage_id:
                audio_url = last_audio_url

            q = {
                "questionId":   qid,
                "skill":        row[1] or "listening",
                "unitId":       row[2] or "LIS",
                "lessonId":     normalize_lesson_id(row[3]),
                "topic":        row[4] or "",
                "passageId":    str(passage_id) if passage_id else "",
                "audioUrl":     audio_url,
                "questionType": row[7] or "multiple_choice",
                "questionText": row[8] or "",
                "options":      build_options(row[9], row[10], row[11], row[12]),
                "correctAnswer":(row[13] or "").strip() if row[13] else "",
                "explanation":  row[14] or "",
            }
            out.append(q)

        else:
            # GRAM / Vocab cols: question_id, skill, unit_id, lesson_id, topic, question_type,
            # question_text, passage_text, option_a, option_b, option_c, option_d,
            # correct_answer, explanation, audio_url, image_url, note
            q = {
                "questionId":   qid,
                "skill":        row[1] or "",
                "unitId":       row[2] or "",
                "lessonId":     normalize_lesson_id(row[3]),
                "topic":        row[4] or "",
                "questionType": row[5] or "multiple_choice",
                "questionText": row[6] or "",
                "options":      build_options(row[8], row[9], row[10], row[11]),
                "correctAnswer":(row[12] or "").strip() if row[12] else "",
                "explanation":  row[13] or "",
            }
            out.append(q)

    return out


# === Read all sources =========================================================

print("Reading GRAM.xlsx ...")
gram_rows = read_xlsx(BASE + 'GRAM.xlsx')
gram_qs   = parse_questions_sheet(gram_rows, has_passage=False, has_audio=False)

print("Reading Vocab.xlsx ...")
vocab_rows = read_xlsx(BASE + 'Vocab.xlsx')
vocab_qs   = parse_questions_sheet(vocab_rows, has_passage=False, has_audio=False)

print("Reading REA.xlsx ...")
rea_rows = read_xlsx(BASE + 'REA.xlsx')
rea_qs   = parse_questions_sheet(rea_rows, has_passage=True, has_audio=False)

print("Reading LIS.xlsx ...")
lis_rows = read_xlsx(BASE + 'LIS.xlsx')
lis_qs   = parse_questions_sheet(lis_rows, has_passage=False, has_audio=True)

print("Reading WRI.xlsx ...")
wri_rows = read_xlsx(BASE + 'WRI.xlsx')
wri_qs   = parse_questions_sheet(wri_rows, is_writing=True)

# Print counts per subject/lesson
def count_breakdown(qs, label):
    breakdown = {}
    for q in qs:
        key = q['lessonId']
        breakdown[key] = breakdown.get(key, 0) + 1
    print(f"  {label}: {len(qs)} questions  → {breakdown}")

print("\n--- Counts ---")
count_breakdown(gram_qs,  "Grammar  ")
count_breakdown(vocab_qs, "Vocab    ")
count_breakdown(rea_qs,   "Reading  ")
count_breakdown(lis_qs,   "Listening")
count_breakdown(wri_qs,   "Writing  ")

# === Speaking (kept from old data.json) ======================================

speaking_qs = [
    {"questionId":"SPE001","skill":"speaking","unitId":"SPE","lessonId":"1",
     "topic":"Pronunciation","questionType":"multiple_choice",
     "questionText":"Word stress refers to ___.",
     "options":[{"key":"A","text":"which syllable is emphasized"},
                {"key":"B","text":"how loud you speak"},
                {"key":"C","text":"the speed of speech"},
                {"key":"D","text":"spelling"}],
     "correctAnswer":"A",
     "explanation":"Word stress is the emphasis placed on a particular syllable in a word."},
    {"questionId":"SPE002","skill":"speaking","unitId":"SPE","lessonId":"1",
     "topic":"Pronunciation","questionType":"multiple_choice",
     "questionText":"In 'photograph', the stress falls on ___.",
     "options":[{"key":"A","text":"the first syllable"},
                {"key":"B","text":"the second syllable"},
                {"key":"C","text":"the last syllable"},
                {"key":"D","text":"no syllable"}],
     "correctAnswer":"A","explanation":"PHO-to-graph: stress on the first syllable."},
    {"questionId":"SPE003","skill":"speaking","unitId":"SPE","lessonId":"1",
     "topic":"Pronunciation","questionType":"multiple_choice",
     "questionText":"Intonation refers to ___.",
     "options":[{"key":"A","text":"the rise and fall of the voice"},
                {"key":"B","text":"spelling rules"},
                {"key":"C","text":"vocabulary size"},
                {"key":"D","text":"grammar rules"}],
     "correctAnswer":"A","explanation":"Intonation is the melody or pitch pattern of the voice in speech."},
    {"questionId":"SPE004","skill":"speaking","unitId":"SPE","lessonId":"2",
     "topic":"Conversation","questionType":"multiple_choice",
     "questionText":"A common way to start a conversation in English is ___.",
     "options":[{"key":"A","text":"'How's it going?'"},
                {"key":"B","text":"'Goodbye!'"},
                {"key":"C","text":"'I'm leaving.'"},
                {"key":"D","text":"Silence"}],
     "correctAnswer":"A","explanation":"'How's it going?' is a friendly, informal greeting."},
    {"questionId":"SPE005","skill":"speaking","unitId":"SPE","lessonId":"2",
     "topic":"Conversation","questionType":"multiple_choice",
     "questionText":"'Small talk' usually involves ___.",
     "options":[{"key":"A","text":"deep philosophical issues"},
                {"key":"B","text":"light topics like weather or weekend plans"},
                {"key":"C","text":"business contracts"},
                {"key":"D","text":"personal financial details"}],
     "correctAnswer":"B","explanation":"Small talk uses casual, neutral topics to build rapport."},
    {"questionId":"SPE006","skill":"speaking","unitId":"SPE","lessonId":"2",
     "topic":"Conversation","questionType":"multiple_choice",
     "questionText":"A polite way to end a conversation is ___.",
     "options":[{"key":"A","text":"'It was nice talking to you.'"},
                {"key":"B","text":"Walking away silently"},
                {"key":"C","text":"'You bore me.'"},
                {"key":"D","text":"'Stop talking.'"}],
     "correctAnswer":"A","explanation":"'It was nice talking to you' is a friendly, polite closing."},
    {"questionId":"SPE007","skill":"speaking","unitId":"SPE","lessonId":"3",
     "topic":"Presentation","questionType":"multiple_choice",
     "questionText":"A good presentation opening should ___.",
     "options":[{"key":"A","text":"grab the audience's attention"},
                {"key":"B","text":"be long and detailed"},
                {"key":"C","text":"start with an apology"},
                {"key":"D","text":"be silent"}],
     "correctAnswer":"A","explanation":"A strong hook engages the audience from the start."},
    {"questionId":"SPE008","skill":"speaking","unitId":"SPE","lessonId":"3",
     "topic":"Presentation","questionType":"multiple_choice",
     "questionText":"'Signposting language' helps the audience ___.",
     "options":[{"key":"A","text":"follow the structure of your talk"},
                {"key":"B","text":"find the exit"},
                {"key":"C","text":"ignore you"},
                {"key":"D","text":"translate"}],
     "correctAnswer":"A",
     "explanation":"Signposting phrases (like 'Firstly', 'Next', 'In conclusion') guide the listener through your talk."},
    {"questionId":"SPE009","skill":"speaking","unitId":"SPE","lessonId":"3",
     "topic":"Presentation","questionType":"multiple_choice",
     "questionText":"When presenting, you should make eye contact ___.",
     "options":[{"key":"A","text":"with the audience regularly"},
                {"key":"B","text":"only with the floor"},
                {"key":"C","text":"only with one person the whole time"},
                {"key":"D","text":"never"}],
     "correctAnswer":"A",
     "explanation":"Regular eye contact with different audience members builds connection and confidence."},
]

all_questions = gram_qs + vocab_qs + rea_qs + lis_qs + wri_qs + speaking_qs

# === Lessons ==================================================================

lessons = [
    # Grammar
    {"subjectId":"grammar","lessonId":"1","title":"Present Simple & Continuous",
     "description":"Express habits, routines, and actions happening now.",
     "content":"Present Simple (S + V/Vs) for habits, facts, and routines. Present Continuous (S + am/is/are + V-ing) for actions happening now or temporary actions.",
     "order":1,"imageUrl":"",
     "examples":["I drink coffee every morning.","Look! The baby is crying.","Water boils at 100°C."],
     "hasQuiz":True},
    {"subjectId":"grammar","lessonId":"2","title":"Past Simple",
     "description":"Talk about completed actions in the past.",
     "content":"Past Simple uses V-ed for regular verbs and special forms for irregular verbs (go→went, break→broke). Use 'did' for questions and negatives.",
     "order":2,"imageUrl":"",
     "examples":["I went to Da Lat last weekend.","She finished her homework yesterday.","Did you watch the movie last night?"],
     "hasQuiz":True},
    {"subjectId":"grammar","lessonId":"3","title":"Future Forms (Will & Going to)",
     "description":"Talk about future plans, predictions, and promises.",
     "content":"Use 'will' for spontaneous decisions, predictions, and promises. Use 'be going to' for plans and predictions based on present evidence.",
     "order":3,"imageUrl":"",
     "examples":["I will call you tomorrow.","We are going to have a party.","Look at the clouds! It is going to rain."],
     "hasQuiz":True},
    {"subjectId":"grammar","lessonId":"Test","title":"Grammar Test",
     "description":"Mixed grammar test covering all 3 lessons.",
     "content":"Review and consolidate all grammar topics: Present Simple, Present Continuous, Past Simple, Future Forms.",
     "order":4,"imageUrl":"",
     "examples":["Mixed tenses","All grammar topics","15 questions"],
     "hasQuiz":True},

    # Vocabulary
    {"subjectId":"vocabulary","lessonId":"1","title":"Food & Drink",
     "description":"Common vocabulary related to food and beverages.",
     "content":"Learn essential words for ordering food, describing taste, and discussing meals.",
     "order":1,"imageUrl":"",
     "examples":["delicious","spicy","vegetarian","dessert"],"hasQuiz":True},
    {"subjectId":"vocabulary","lessonId":"2","title":"Travel & Transportation",
     "description":"Vocabulary for traveling and getting around.",
     "content":"Master words used at airports, train stations, hotels, and on public transport.",
     "order":2,"imageUrl":"",
     "examples":["luggage","direct flight","round-trip","customs"],"hasQuiz":True},
    {"subjectId":"vocabulary","lessonId":"3","title":"Work & Daily Routine",
     "description":"Professional vocabulary for the workplace and everyday routine.",
     "content":"Build a strong vocabulary for meetings, deadlines, commuting, and daily activities.",
     "order":3,"imageUrl":"",
     "examples":["overtime","deadline","commute","colleague"],"hasQuiz":True},
    {"subjectId":"vocabulary","lessonId":"Test","title":"Vocabulary Test",
     "description":"Mixed vocabulary test covering all 3 lessons.",
     "content":"Review vocabulary from Food & Drink, Travel, and Work & Daily Routine.",
     "order":4,"imageUrl":"",
     "examples":["Mixed topics","All vocabulary","15 questions"],"hasQuiz":True},

    # Reading
    {"subjectId":"reading","lessonId":"1","title":"Daily Life",
     "description":"Read a short passage about a student's daily routine.",
     "content":"Practice reading comprehension with a passage about Lan, a 16-year-old student. Focus on identifying main ideas and specific details.",
     "order":1,"imageUrl":"",
     "examples":["Main idea","Specific details","Daily activities"],"hasQuiz":True},
    {"subjectId":"reading","lessonId":"2","title":"Travel Experiences",
     "description":"Read about a family trip to Da Lat.",
     "content":"Practice with a travel-related passage. Identify destinations, activities, and details about the trip.",
     "order":2,"imageUrl":"",
     "examples":["Destination details","Activities","Personal experiences"],"hasQuiz":True},
    {"subjectId":"reading","lessonId":"3","title":"Environment & Climate Change",
     "description":"Read about climate change and its global impact.",
     "content":"Practice reading academic passages. Identify causes, effects, and proposed solutions to environmental problems.",
     "order":3,"imageUrl":"",
     "examples":["Causes & effects","Global issues","Vocabulary in context"],"hasQuiz":True},
    {"subjectId":"reading","lessonId":"Test","title":"Reading Test - Social Media",
     "description":"Reading test on the topic of social media.",
     "content":"Read a longer academic passage about social media and answer 12 comprehension questions.",
     "order":4,"imageUrl":"",
     "examples":["Long passage","Inference","Vocabulary"],"hasQuiz":True},

    # Writing
    {"subjectId":"writing","lessonId":"1","title":"Basic Writing",
     "description":"Practice basic paragraph writing.",
     "content":"Self-introduction, daily routine, and writing about your family. Use Present Simple and basic vocabulary.",
     "order":1,"imageUrl":"",
     "examples":["Self introduction","Daily routine","My family"],"hasQuiz":True},
    {"subjectId":"writing","lessonId":"2","title":"Descriptive Writing",
     "description":"Describe places and memorable events.",
     "content":"Use adjectives and sensory words to describe your hometown, favorite places, and memorable days.",
     "order":2,"imageUrl":"",
     "examples":["My hometown","Favorite place","A memorable day"],"hasQuiz":True},
    {"subjectId":"writing","lessonId":"3","title":"Opinion & Formal Writing",
     "description":"Express opinions and write formal emails.",
     "content":"Give clear opinions with reasons. Write formal/informal emails with proper structure.",
     "order":3,"imageUrl":"",
     "examples":["Opinion essay","Email invitation","Formal structure"],"hasQuiz":True},
    {"subjectId":"writing","lessonId":"Test","title":"Writing Test",
     "description":"Writing test covering opinion, descriptive, and email tasks.",
     "content":"Three writing prompts covering the three styles.",
     "order":4,"imageUrl":"",
     "examples":["Opinion","Descriptive","Email"],"hasQuiz":True},

    # Listening
    {"subjectId":"listening","lessonId":"1","title":"Phone Message",
     "description":"Listen to a business phone call.",
     "content":"A phone call from Marina Silva at Old Time Toys to John about new products and price information.",
     "order":1,"imageUrl":"",
     "examples":["Caller's name","Company","Email address"],"hasQuiz":True},
    {"subjectId":"listening","lessonId":"2","title":"Staff Briefing",
     "description":"Listen to a company announcement.",
     "content":"A staff briefing about an employee leaving and changes to the car park and canteen payment.",
     "order":2,"imageUrl":"",
     "examples":["Employee changes","Car park","Cashless canteen"],"hasQuiz":True},
    {"subjectId":"listening","lessonId":"3","title":"Birthday Party Invitation",
     "description":"Listen to a phone message about a birthday party.",
     "content":"A phone message inviting you to a birthday party at the cousin's house in the countryside.",
     "order":3,"imageUrl":"",
     "examples":["Party location","Date","Directions"],"hasQuiz":True},
    {"subjectId":"listening","lessonId":"Test","title":"Listening Test - Project Meeting",
     "description":"Listen to a project meeting discussion.",
     "content":"A team meeting about a new project: timeline, leadership, and decision making with agile vs. waterfall approaches.",
     "order":4,"imageUrl":"",
     "examples":["Meeting roles","Decisions","Opinions"],"hasQuiz":True},

    # Speaking
    {"subjectId":"speaking","lessonId":"1","title":"Pronunciation Basics",
     "description":"Speak clearly with correct pronunciation.",
     "content":"Master vowel sounds, consonants, word stress, and intonation to be easily understood in English.",
     "order":1,"imageUrl":"",
     "examples":["Long vs short vowels","Word stress","Sentence intonation"],"hasQuiz":True},
    {"subjectId":"speaking","lessonId":"2","title":"Conversation Skills",
     "description":"Hold natural everyday conversations.",
     "content":"Learn how to start, maintain, and end conversations with greetings, small talk, and polite endings.",
     "order":2,"imageUrl":"",
     "examples":["Greetings","Small talk topics","Polite goodbyes"],"hasQuiz":True},
    {"subjectId":"speaking","lessonId":"3","title":"Presentation Skills",
     "description":"Deliver effective presentations in English.",
     "content":"Structure your talk, use signposting language, and engage your audience with clear delivery.",
     "order":3,"imageUrl":"",
     "examples":["Opening hook","Signposting phrases","Strong closing"],"hasQuiz":True},
]

# === Validation ===============================================================

bad = []
for q in all_questions:
    if q.get("questionType") == "multiple_choice":
        if q.get("correctAnswer") not in ("A","B","C","D"):
            bad.append((q["questionId"], "bad correctAnswer:" + str(q.get("correctAnswer"))))
        if not q.get("options") or len(q["options"]) != 4:
            bad.append((q["questionId"], "bad options"))
        if not q.get("questionText"):
            bad.append((q["questionId"], "no questionText"))
        if not q.get("lessonId"):
            bad.append((q["questionId"], "no lessonId"))
if bad:
    print("\n!! Validation issues:")
    for b in bad:
        print(" ", b)
else:
    print("\nValidation OK")

print(f"\nTotal lessons:   {len(lessons)}")
print(f"Total questions: {len(all_questions)}")

with open(OUT, 'w', encoding='utf-8') as f:
    json.dump({"lessons": lessons, "questions": all_questions}, f, ensure_ascii=False, indent=2)
print(f"Wrote {OUT}")
