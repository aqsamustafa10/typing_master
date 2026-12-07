# 🎯 Typing Master Challenge — DSA Edition + Multiplayer Race

A full-featured **JavaFX desktop typing game** inspired by Typing Master, with **8 integrated DSA algorithms** and a **LAN multiplayer race** feature.

---

## 🚀 Quick Start

### Run the Application
```bat
run.bat
```

### Test Multiplayer (Two windows on same PC)
```bat
run_multiplayer_test.bat
```

### Run DSA Test Suite
```bat
test_dsa.bat
```

---

## ✨ Features

### 🖥️ Single Player Mode
| Screen | Description |
|---|---|
| ⌨ Typing Challenge | 60-second timed test with real-time WPM & accuracy |
| 📋 Challenge Queue | FIFO queue of upcoming paragraphs |
| 📊 Mistake Analytics | HashMap of character frequency & errors |
| 💡 Trie Autocomplete | Live prefix autocomplete demo |
| 🏆 Top Leaderboard | Sorted scores with binary search |
| ⚙ DSA Inspector | Live status of all 8 algorithms |

### 🌐 Multiplayer Race (NEW!)
- **Create a challenge room** — generates an 8-character room code
- **Share the code** with a friend on the same LAN/WiFi
- **Both players type the same paragraph** simultaneously
- **Live opponent stats** — see their WPM and accuracy in real time
- **Race progress bars** — visual comparison of typing positions
- **Winner announced** at the end with score comparison

---

## 🧠 8 DSA Algorithms Integrated

| DSA | Where Used |
|---|---|
| **Array** | Words and characters stored in `CustomArray<T>` |
| **String Matching (KMP + Levenshtein)** | Typed text vs original text comparison |
| **Stack** | Undo typing (Backspace history) |
| **Queue** | FIFO pipeline of upcoming challenges |
| **HashMap** | Character frequency + mistake tracking |
| **Trie** | Word autocomplete prefix tree |
| **Sorting (QuickSort + MergeSort)** | Leaderboard ranked by score |
| **Binary Search** | Player lookup in sorted leaderboard |

---

## 🌐 Multiplayer How-To

### Same Machine (Local Test)
1. Run `run_multiplayer_test.bat` → opens 2 windows
2. **Window 1 (Host)**: Click `🌐 Multiplayer Race` → Enter your name → Click **Create Challenge**
3. Note the **8-char room code** (e.g. `7F2A4B3C`)
4. **Window 2 (Guest)**: Click `🌐 Multiplayer Race` → Enter your name → Paste code → Click **Join**
5. After guest joins, server auto-counts down 3–2–1 → **Race begins!**
6. Both players type the same paragraph — highest WPM wins 🏆

### Two PCs on Same WiFi/LAN
1. **PC 1 (Host)**: Run app → Multiplayer Race → Create Challenge → note the **room code**
2. **PC 2 (Guest)**: Run app → Multiplayer Race → paste code → Join
3. The room code encodes the host's LAN IP address automatically

### Technical Details
- Protocol: **TCP Sockets** (pure Java, no external library)
- Port: **7891** (make sure Windows Firewall allows it)
- Room code: **8-character Base36** encoding of `IP:port`
- Progress updates sent every **2 seconds**
- Race duration: **60 seconds**

---

## 🛠️ Build & Run

### Requirements
- Java 17 (Microsoft JDK or any OpenJDK 17+)
- JavaFX 17 JARs in `lib/` folder (included)
- Maven (IntelliJ bundled, or system Maven)

### Compile
```bat
"C:\Program Files\JetBrains\IntelliJ IDEA 2026.1.2\plugins\maven\lib\maven3\bin\mvn.cmd" -o compile
```

### Run Directly
```bat
"C:\Program Files\Microsoft\jdk-17.0.15.6-hotspot\bin\java.exe" ^
  --module-path "lib" ^
  --add-modules javafx.controls,javafx.fxml ^
  -cp "target\classes;src\main\resources" ^
  com.typingmaster.TypingMasterApp
```

---

## 📁 Project Structure

```
typing_master_challange/
├── src/main/java/com/typingmaster/
│   ├── dsa/                    ← 8 DSA implementations
│   │   ├── CustomArray.java
│   │   ├── StringMatcher.java  (KMP + Levenshtein)
│   │   ├── TypingStack.java
│   │   ├── ChallengeQueue.java
│   │   ├── MistakeHashMap.java
│   │   ├── AutocompleteTrie.java
│   │   ├── LeaderboardSorter.java
│   │   └── LeaderboardSearch.java
│   ├── model/                  ← Data models
│   ├── service/                ← Business logic
│   ├── ui/                     ← JavaFX views
│   │   ├── MainWindow.java     (Navigation + layout)
│   │   ├── TypingTestView.java (Main typing test)
│   │   ├── MultiplayerView.java ← NEW: Multiplayer UI
│   │   └── ...
│   └── multiplayer/            ← NEW: Network layer
│       ├── GameProtocol.java   (TCP message protocol)
│       ├── GameServer.java     (Host server)
│       ├── GameClient.java     (Both-side TCP client)
│       └── MultiplayerSession.java (Race state machine)
├── lib/                        ← JavaFX 17 JARs
├── run.bat                     ← Launch app
├── run_multiplayer_test.bat    ← Launch 2 instances for testing
└── test_dsa.bat                ← DSA test suite (27/27 pass)
```

---

## 📊 Performance Metrics

| Metric | Detail |
|---|---|
| Total Source Files | 41 Java files |
| DSA Test Pass Rate | 27/27 (100%) |
| Build Time | ~7 seconds |
| Java Version | 17 (LTS) |
| JavaFX Version | 17.0.8 |
| Network | LAN TCP Sockets (offline, no internet) |
"# typing_master" 
