# Πρωινός Αναγνώστης (morning-reader)

Android εφαρμογή (Kotlin, Compose, Room, AlarmManager, WorkManager) με το πιο πρόσφατο
άρθρο κάθε αρθρογράφου, ομαδοποιημένο ανά σελίδα. Ανανέωση 06:00, 08:00, 12:00 ώρα Ελλάδας.

| Πηγή | Ποιος τη διαβάζει | Πώς |
|---|---|---|
| Capital, Mononews | `scraper/` στο GitHub Actions → `data/articles.json` | δηλωμένος συντάκτης |
| Liberal, Καθημερινή | το κινητό | Google News RSS, κατά προσέγγιση |

Αποθηκεύονται μόνο τίτλος, σύνδεσμος και ημερομηνία. Τα άρθρα ανοίγουν στην κανονική τους σελίδα.
Τα άρθρα δείχνονται σε λειτουργία ανάγνωσης (`assets/reader.js`, με τη Readability της Mozilla, Apache 2.0)
και το παράθυρο cookies απορρίπτεται αυτόματα όπου υπάρχει επιλογή απόρριψης (`assets/consent.js`).
Αρθρογράφοι και πηγές ορίζονται στο `scraper/sources.json`.

    pip install -r scraper/requirements.txt pytest
    python scraper/scrape.py data/articles.json
    python -m pytest scraper
    cp data/articles.json android/app/src/main/assets/   # αντίγραφο για πρώτη εκκίνηση
    cd android && ./gradlew assembleDebug testDebugUnitTest

Για αυτόματη ενημέρωση των Capital/Mononews, χτίσε με `-PfeedUrl=<raw URL του data/articles.json>`
ή βάλε τη διεύθυνση στις Ρυθμίσεις της εφαρμογής.
