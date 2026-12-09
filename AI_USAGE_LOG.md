# AI usage log

Record EVERY use of an AI assistant for this assignment (chatbots, coding assistants, IDE
completion). Undeclared use is academic misconduct; declared use is assessed in the viva.

| Date       | Member   | Tool    | What I asked (short)                                                              | What I used from the answer       | Files affected |
|------------|----------|---------|-----------------------------------------------------------------------------------|-----------------------------------|----------------|
| 27/11/2026 | Josh  | Claude | How to calculate the minute difference between two LocalTime fields | the ChronoUnit.MINUTES.between line in reschedule method  | MyGroomingService |
| 28/11/2026 | Josh  | Claude | Provide me the regex pattern for password and email so that I can validate it for owner registeration. | The regex for password and email matching | MyAccountService |
| 29/11/2026 | Zendric  | ChatGpt | Rule P3 and P5 ambiguities and interpretation.  | Parts of the explanation . | None           |
| 29/11/2026 | Zendric  | ChatGpt | Give me scenarios for me to check whether my AI is working for checkavailability. | The questions used to test the AI | None           |
| 29/11/2026 | Yew Xin Yi  | Grammerly | Automatic show grammer errors and word improvements  | Use the suggestion of word choice and grammer correction | None           |
| 29/11/2026 | Yew Xin Yi  | ChatGpt | Understanding of PartA's task, including what needs to be done and definitions of some task that I'm not clear of | Guiding structure of what's needed to be written in the report| None           |
| 27/11/2026 | Phang Nynx | Claude  | What and how do I get trace line.                                                 | Tried to record trace.            | None           |
| 27/11/2026 | Phang Nynx | Claude  | Tips on drawing sequence diagram                                                  | Format reference.                 | Report         |
| 5/12/2026 | Josh | Claude  | How do i implement staggered fade in and movement animations for a list of children of nodes                                                  | added animations.playStaggeredEntrance                 | animations         |
| 5/12/2026 | Josh | Claude  | How can i convert the chats response which includes bold and italic parts and make it so that the response correctly bolds or italicizes in the UI                                                   | converted Label to TextFlow in AgentPawChatController and parses markdown style model response using createFormattedTextFlow and styledText                | AgentPawChatController         |
| 8/12/2026 | Josh | Claude  | How do i implement handleSaveProfile, thinking of adding editUserAccount to MyAccountService | added MyAccountService.editUserAccount and handleSaveProfile logic | MyAccountService, AccountSettingsController |
| 8/12/2026 | Josh | Claude  | Redo cancel/reschedule + first visit discount fix without a separate service class, keep it in the controllers | moved discount/id/cancel/replace logic into private controller methods, kept UserSession pendingReschedule | BookAppointmentController, MyAppointmentsController, UserSession |
| 8/12/2026 | Josh | Claude  | Block bookings on Mondays (open Tue-Sun 9-6) on calendar in appointments | added Monday check in DatePicker dayCellFactory in initialize | BookAppointmentController |
| 8/12/2026 | Josh | Claude  | Agent Paw chat: shift+enter newlines, sent/replied times + response duration, fun "thinking" comments with pet visuals while waiting | added TextArea input with Enter/Shift+Enter handling, Sent/Replied/took labels, thinking bubble with paw-print trail + phase comments, Animations.fadeIn/startBobbing, new CSS | AgentPawChatController, AgentPawChat.fxml, Animations, styles.css |
| 8/12/2026 | Josh | Claude  | Make the waiting animations more unique with actual pets (paws moving left-right, fun pet animations), mini pets of breeds later for My Pets | added PetSprite (vector mini pets for all 16 breeds), ThinkingScenes (7 pet scenes), phase->scene switching in controller, thinking-ground CSS | PetSprite, ThinkingScenes, AgentPawChatController, styles.css |
| 8/12/2026 | Josh | Claude | nicer scrollbar css when there are multiple appointments in one day | added .cell-scroll thin scrollbar CSS | styles.css |
| 8/12/2026 | Josh | Claude | Add nimated mini pet of the matching breed to each My Pets card | added PetCardArt util | PetCardArt |