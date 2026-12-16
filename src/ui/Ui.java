package ui;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import model.*;
import service.*;
import storage.*;

public class Ui {
    private static final int WIDTH = 96;
    private static final int LEFT_W = 24;
    private static final int RIGHT_W = 69;
    private static final int VIEW_ROWS = 16;
// those are ANSI escape sequence constants , you can say colors :) , they may not shown correctly in some terminals 
    private static final String RESET = "\u001B[0m"; // RESET restores normal text formatting
    private static final String BOLD = "\u001B[1m"; // makes text bold
    private static final String TEAL = "\u001B[38;2;45;212;191m";// foreground color
    private static final String BLUE = "\u001B[38;2;56;189;248m";
    private static final String TEXT = "\u001B[38;2;248;250;252m";
    private static final String MUTED = "\u001B[38;2;148;163;184m";
    private static final String DIM = "\u001B[38;2;100;116;139m";
    private static final String BORDER = "\u001B[38;2;51;65;85m";
    private static final String CORAL = "\u001B[38;2;248;113;113m";
    private static final String GREEN = "\u001B[38;2;52;211;153m";
    private static final String BG_ACTIVE = "\u001B[48;2;23;37;84m"; // active background colors

    private enum Tab { INBOX, SEND, CONTACTS, FAVORITES }// enum is fixed data const and at this case its those four 
    // why i did not use int ???????????? , i searched stackoverflow /*
    // mostly they said a confusing code would appear , most importantely it can take any values i tried it once and the whole code become
    // more weird than this  */

    private final DataStore store;
    private final FileStorage fileStorage;
    private final AuthService authService;
    private final MessagingService messagingService;
    private final SocialService socialService;
    private final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);/*i used old out and input methods simply
    because i saw some refrence like vim uses them and another java librariies used this too */
    private final PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("MMM d HH:mm", Locale.ENGLISH);// habiba suggestion
// those are instance fields that stores the current TUI state and the default return is 0 or false and this is decided whether if they initallized or not 
    private User currentUser;
    private Tab activeTab = Tab.INBOX;// this means thats active tab starts with this , the (enum) the default 
    private boolean revealId;
    private int page;
    private boolean contactsSorted;
    private String statusText = "";
    private boolean statusError;
    private boolean altScreenActive;
/*these are a tricky one , those are the dependincies , not MODEL thats it nothing more  */
    public Ui(DataStore store, FileStorage fileStorage, AuthService authService,// a consturcutor for ui , nothing intresting here 
              MessagingService messagingService, SocialService socialService) {
        this.store = store;
        this.fileStorage = fileStorage;
        this.authService = authService;
        this.messagingService = messagingService;
        this.socialService = socialService;
    }

    public void start() { // start , seriously ? the main lifecycle that do a job 
        Thread hook = new Thread(() -> setAltScreen(false));
        Runtime.getRuntime().addShutdownHook(hook);
        setAltScreen(true);
        boolean normalExit = false;
        try {
            boolean running = true;
            while (running) {
                running = (currentUser == null) ? runAuthScreen() : runDashboardScreen();/*Terniary operation broooo
                so what it does ? no user looged in ? display the login , looged in ? display the dashboard , stops 
                if returns false and these runAuth bla bla bla are in the code below so this code is written from diffrent parts */
            }
            saveSafely();
            normalExit = true;
        } finally {
            clearSessionState();
            setAltScreen(false);
            if (normalExit) {
                out.println("Thank you");
                out.flush();
            }
            try { Runtime.getRuntime().removeShutdownHook(hook); } catch (IllegalStateException ignored) {}
        }
    }

    // AUTH SCREEN

   // from here everything is in a private class , for my knowldge i saw people made it private beacuase they are a lot 
   // a numerous lines of code ach with switch statments and cases , so private at this case is very convincving 

   // each class do a job and all of them together make the whole TUI 

   // each one nealy have the same idea , loops that do a function and IO streams , they are overwhelming and sometimes magic happes 
   // but genrally they are understandable , and do not forget to ask for a better to do this because the docs and tutorials and even ai 
   // somehow are not covering this that much , all of this is inspierd from VIM and another terminal apps, docs and youtube videos before the ice age 

    private boolean runAuthScreen() {
        renderAuthScreen();
        String choice = readLine(color(MUTED, "Select [1/2/0]: "));
        if (choice == null || "0".equals(choice)) return false;
        switch (choice) {
            case "1" -> handleAuth(false);
            case "2" -> handleAuth(true);
            default -> setStatus("Invalid option.", true);
        }
        return true;
    }

    private void handleAuth(boolean signUp) {
        String name = readLine(color(BLUE, "  Account name: "));
        if (name == null) return;
        String password = readPassword(color(BLUE, "  Password: "));
        if (password == null) return;

        User user = signUp ? authService.signUp(name, password) : authService.login(name, password);
        if (user == null) {
            setStatus(signUp ? "Sign up failed." : "Invalid login.", true);
            return;
        }
        currentUser = user;
        activeTab = Tab.INBOX;
        revealId = false;
        page = 0;
        if (signUp) {
            saveSafely();
            showModalCard("RECEIVER ID", "", List.of(
                    "",
                    center(color(BOLD + BLUE, "[ " + user.receiverId() + " ]"), WIDTH - 6)
            ), color(TEAL, "Press Enter..."));
            setStatus("Account created.", false);
        } else {
            setStatus("", false);
        }
    }

    private void renderAuthScreen() {
        StringBuilder sb = new StringBuilder(2048);/*HOnestly i enjoyed learning this , this is a string builder , intialized 
        pretty like input in a way , this is very useful in TUI programms as its accepts data from anytype , it have methods append and insert 
        append add these chars at the end and insert ad them at specfic point  */
        sb.append("\u001B[H\u001B[2J").append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        sb.append(fullLine(" " + color(BOLD + TEAL, "* SARAHA MODIFIED"))).append('\n');
        sb.append(hline('+', '-', '+', WIDTH - 2)).append('\n'); // creates a border line 
        sb.append(fullLine("")).append('\n');
        sb.append(fullLine(center(color(TEAL, "+----------------------------------------------+"), WIDTH - 2))).append('\n');
        sb.append(fullLine(center(color(TEAL, "| ") + padVisible(color(BOLD + TEXT, "[1] Sign In"), 44) + color(TEAL, " |"), WIDTH - 2))).append('\n'); //expands content across the configured width
        sb.append(fullLine(center(color(TEAL, "| ") + padVisible(color(BOLD + TEXT, "[2] Sign Up"), 44) + color(TEAL, " |"), WIDTH - 2))).append('\n');// padVisibile adds spaces to keep the menu items alligned 
        sb.append(fullLine(center(color(TEAL, "| ") + padVisible(color(CORAL, "[0] Exit"), 44) + color(TEAL, " |"), WIDTH - 2))).append('\n');
        sb.append(fullLine(center(color(TEAL, "+----------------------------------------------+"), WIDTH - 2))).append('\n');
        sb.append(fullLine("")).append('\n');
        sb.append(fullLine(center(renderStatusBadge(), WIDTH - 2))).append('\n');
        sb.append(fullLine("")).append('\n');
        sb.append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        out.print(sb);
        out.flush();
    }

    // DASHBOARD SCREEN

    private boolean runDashboardScreen() {
        List<Message> inbox = messagingService.getReceivedInbox(currentUser.hiddenId());
        List<Message> sent = messagingService.getSentMessages(currentUser.hiddenId());
        List<User> contacts = contactsSorted
                ? socialService.getContactsSortedByMessageCount(currentUser.hiddenId())
                : socialService.getSavedContacts(currentUser.hiddenId());
        List<Message> favorites = new ArrayList<>(socialService.getAllFavorites(currentUser.hiddenId()));

        renderDashboard(inbox, sent, contacts, favorites);

        String raw = readLine(color(MUTED, "> "));
        if (raw == null) return false;
        if (raw.isEmpty()) return true;

        String[] parts = raw.split("\\s+", 2);
        String cmd = parts[0].toLowerCase(Locale.ENGLISH);
        String arg = parts.length > 1 ? parts[1].trim() : "";

        switch (cmd) {
            case "1" -> switchTab(Tab.INBOX);
            case "2" -> switchTab(Tab.SEND);
            case "3" -> switchTab(Tab.CONTACTS);
            case "4" -> switchTab(Tab.FAVORITES);
            case "i" -> {
                revealId = !revealId;
                setStatus(revealId ? "ID shown." : "ID masked.", false);
            }
            case "u" -> handleUndoLastSent();
            case "n" -> page++;
            case "b" -> page = Math.max(0, page - 1);
            case "0" -> {
                saveSafely();
                clearSessionState();
                setStatus("Logged out.", false);
            }
            default -> handleTabCommand(cmd, arg, inbox, contacts, favorites);
        }
        return true;
    }

    private void handleTabCommand(
            String cmd, String arg, List<Message> inbox, List<User> contacts, List<Message> favorites
    ) {
        switch (activeTab) {
            case INBOX -> {
                if ("r".equals(cmd)) handleReply(inbox, arg);
                else if ("f".equals(cmd)) handleAddFavorite(inbox, arg);
                else if ("v".equals(cmd)) handleViewMessage(inbox, arg);
                else setStatus("Invalid command.", true);
            }
            case SEND -> {
                if ("s".equals(cmd)) handleSendMessage(arg);
                else setStatus("Invalid command.", true);
            }
            case CONTACTS -> handleContactsMenu(cmd, arg, contacts);
            case FAVORITES -> {
                if ("p".equals(cmd)) handlePollFavorite();
                else if ("v".equals(cmd)) handleViewMessage(favorites, arg);
                else setStatus("Invalid command.", true);
            }
        }
    }

    private void handleContactsMenu(String cmd, String arg, List<User> contacts) {
        if ("a".equals(cmd)) handleAddContact(arg);
        else if ("d".equals(cmd)) handleRemoveContact(contacts, arg);
        else if ("m".equals(cmd)) handleMessageContact(contacts, arg);
        else if ("f".equals(cmd)) {
            String key = arg.isEmpty() ? readLine(color(BLUE, "  Search (name/ID): ")) : arg;
            if (key == null || key.isEmpty()) return;
            User found = socialService.searchContact(currentUser.hiddenId(), key);
            setStatus(found != null
                    ? "Found: " + found.receiverId() + " (" + messagingService.countMessagesWith(currentUser.hiddenId(), found.hiddenId()) + " msgs)"
                    : "Not found.", found == null);
        } else if ("s".equals(cmd)) {
            contactsSorted = !contactsSorted;
            page = 0;
            setStatus(contactsSorted ? "Sorted by message count." : "Default order.", false);
        } else setStatus("Invalid command.", true);
    }

    private void switchTab(Tab tab) {
        activeTab = tab;
        page = 0;
        statusText = "";
    }

    // ACTIONS

    private void handleSendMessage(String targetArg) {
        String receiverId = targetArg.isEmpty() ? readLine(color(BLUE, "  Recipient ID: ")) : targetArg;
        if (receiverId == null || receiverId.isEmpty()) { setStatus("Cancelled.", true); return; }
        String text = readLine(color(BLUE, "  Message: "));
        if (text == null) return;
        if (messagingService.sendMessage(currentUser.hiddenId(), receiverId, text) == null) {
            setStatus("Send failed.", true);
            return;
        }
        saveSafely();
        setStatus("Sent.", false);
    }

    private void handleReply(List<Message> inbox, String arg) {
        Message target = pickByOneBasedIndex(inbox, arg, "Message #");
        if (target == null) return;
        String text = readLine(color(BLUE, "  Reply: "));
        if (text == null) return;
        if (messagingService.replyToMessage(currentUser.hiddenId(), target, text) == null) {
            setStatus("Reply failed.", true);
            return;
        }
        saveSafely();
        setStatus("Replied.", false);
    }

    private void handleAddFavorite(List<Message> inbox, String arg) {
        Message target = pickByOneBasedIndex(inbox, arg, "Message #");
        if (target == null) return;
        boolean added = socialService.addFavorite(currentUser.hiddenId(), target);
        if (added) saveSafely();
        setStatus(added ? "Saved." : "Already saved.", !added);
    }

    private void handleUndoLastSent() {
        if (messagingService.undoLastSent(currentUser.hiddenId()) == null) {
            setStatus("Empty.", true);
            return;
        }
        saveSafely();
        setStatus("Undone.", false);
    }

    private void handleAddContact(String arg) {
        String id = arg.isEmpty() ? readLine(color(BLUE, "  Receiver ID: ")) : arg;
        if (id == null || id.isEmpty()) { setStatus("Cancelled.", true); return; }
        boolean added = socialService.addContactByReceiverId(currentUser.hiddenId(), id);
        if (added) saveSafely();
        setStatus(added ? "Saved." : "Failed.", !added);
    }

    private void handleRemoveContact(List<User> contacts, String arg) {
        String raw = arg.isEmpty() ? readLine(color(BLUE, "  Contact # or ID: ")) : arg;
        if (raw == null || raw.isEmpty()) return;
        String targetReceiverId = raw;
        try {
            int idx = Integer.parseInt(raw) - 1;
            if (idx >= 0 && idx < contacts.size()) targetReceiverId = contacts.get(idx).receiverId();
        } catch (NumberFormatException ignored) {}
        boolean removed = socialService.removeContactByReceiverId(currentUser.hiddenId(), targetReceiverId);
        if (removed) saveSafely();
        setStatus(removed ? "Removed." : "Not found.", !removed);
    }

    private void handleMessageContact(List<User> contacts, String arg) {
        User target = pickByOneBasedIndex(contacts, arg, "Contact #");
        if (target != null) handleSendMessage(target.receiverId());
    }

    private void handlePollFavorite() {
        if (socialService.pollOldestFavorite(currentUser.hiddenId()) == null) {
            setStatus("Empty.", true);
            return;
        }
        saveSafely();
        setStatus("Removed.", false);
    }

    private void handleViewMessage(List<Message> list, String arg) {
        Message msg = pickByOneBasedIndex(list, arg, "Message #");
        if (msg == null) return;
        List<String> lines = new ArrayList<>();
        for (String line : wrapText(msg.text(), WIDTH - 6)) lines.add(color(TEXT, line));
        showModalCard("MESSAGE", formatTime(msg.timestamp()), lines, color(TEAL, "Press Enter..."));
    }

    private void showModalCard(String title, String subtitle, List<String> lines, String prompt) {
        StringBuilder sb = new StringBuilder(1024);
        sb.append("\u001B[H\u001B[2J").append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        String hdr = " " + color(BOLD + TEAL, title)
                + (subtitle.isEmpty() ? "" : color(DIM, "  -  ") + color(MUTED, subtitle));
        sb.append(fullLine(hdr)).append('\n');
        sb.append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        int max = Math.min(lines.size(), VIEW_ROWS);
        for (int i = 0; i < VIEW_ROWS; i++) sb.append(fullLine(i < max ? "  " + lines.get(i) : "")).append('\n');
        sb.append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        out.print(sb);
        out.flush();
        readLine(prompt);
    }

    // RENDERING
// think of render methods like that :
//model & service data -> string builder -> terminal output so that renders means convert current state into displayed one 
// so if say when i am playing for example Counter strike or LOL "the game is rendering"
// this means its doing the job of converting the current state into displayed console output or text in my case :)
// this one was oddly satisfying to made and learn :)
    private void renderDashboard(
            List<Message> inbox, List<Message> sent, List<User> contacts, List<Message> favorites
    ) {
        List<String> leftRows = buildLeftRail(inbox.size(), sent.size(), contacts.size(), favorites.size());
        List<String> rightRows = switch (activeTab) {
            case INBOX -> buildInboxPane(inbox);
            case SEND -> buildSendStackPane(sent);
            case CONTACTS -> buildContactsPane(contacts);
            case FAVORITES -> buildFavoritesQueuePane(favorites);
        };

        StringBuilder sb = new StringBuilder(4096);
        sb.append("\u001B[H\u001B[2J").append(hline('+', '-', '+', WIDTH - 2)).append('\n');

        String idDisplay = revealId ? currentUser.receiverId() : "********";
        String headerLeft = " " + color(GREEN, "*") + color(BOLD + TEXT, " SARAHA MODIFIED");
        String headerRight = color(MUTED, "ID: ") + color(BOLD + BLUE, idDisplay) + " ";
        int gap = Math.max(1, (WIDTH - 2) - visibleLen(headerLeft) - visibleLen(headerRight));
        sb.append(fullLine(headerLeft + " ".repeat(gap) + headerRight)).append('\n');

        sb.append(color(BORDER, "+" + "-".repeat(LEFT_W) + "+" + "-".repeat(RIGHT_W) + "+")).append('\n');
        for (int r = 0; r < VIEW_ROWS; r++) {
            String l = r < leftRows.size() ? leftRows.get(r) : "";
            String p = r < rightRows.size() ? rightRows.get(r) : "";
            sb.append(color(BORDER, "|")).append(padVisible(l, LEFT_W))
              .append(color(BORDER, "|")).append(padVisible(p, RIGHT_W))
              .append(color(BORDER, "|")).append('\n');
        }
        sb.append(color(BORDER, "+" + "-".repeat(LEFT_W) + "+" + "-".repeat(RIGHT_W) + "+")).append('\n');
        sb.append(fullLine(" " + renderStatusBadge())).append('\n');
        sb.append(fullLine(" " + renderKeybindFooter())).append('\n');
        sb.append(hline('+', '-', '+', WIDTH - 2)).append('\n');
        out.print(sb);
        out.flush();
    }

    private List<String> buildLeftRail(int inboxN, int sentN, int contactsN, int favN) {
        return List.of(
                color(DIM, " Catch me if you can !"),// i decided to put that cause what we made makes everone question itself , who the heck i am talking wiht ?
                navItem(Tab.INBOX, "1", "Inbox", inboxN),
                navItem(Tab.SEND, "2", "Send & Stack", sentN),
                navItem(Tab.CONTACTS, "3", "Receiver IDs", contactsN),
                navItem(Tab.FAVORITES, "4", "Favorites", favN),
                color(BORDER, " ----------------------"),
                color(DIM, " QUICK ACTIONS"),
                " " + color(BLUE, "[i]") + color(MUTED, revealId ? " Hide ID" : " Reveal ID"),
                " " + color(BLUE, "[u]") + color(MUTED, " Undo Last Sent"),
                " " + color(CORAL, "[0]") + color(MUTED, " Logout")
        );
    }

    private String navItem(Tab tab, String key, String label, int count) {
        boolean active = activeTab == tab;
        String text = (active ? color(TEAL, "> ") : "  ") + "[" + key + "] " + label;
        String badge = "(" + count + ")";
        int space = Math.max(1, LEFT_W - visibleLen(text) - badge.length() - 1);
        String row = text + " ".repeat(space) + badge + " ";
        return active ? (BG_ACTIVE + BOLD + TEXT + row + RESET) : color(MUTED, row);
    }

    private List<String> buildInboxPane(List<Message> inbox) {
        int perPage = 4;
        int totalPages = Math.max(1, (inbox.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        List<String> rows = initPane("INBOX", "[Page " + (page + 1) + "/" + totalPages + "]");
        if (inbox.isEmpty()) return emptyPane(rows, "No messages.");

        int start = page * perPage;
        int end = Math.min(inbox.size(), start + perPage);
        for (int i = start; i < end; i++) {
            Message msg = inbox.get(i);
            rows.add(" " + color(BOLD + BLUE, (i + 1) + ".") + "  " + color(DIM, formatTime(msg.timestamp())));
            List<String> wrapped = wrapText(msg.text(), RIGHT_W - 6);
            rows.add("    " + color(TEXT, wrapped.get(0)));
            if (wrapped.size() > 1) {
                String second = wrapped.size() > 2 ? truncate(wrapped.get(1), RIGHT_W - 9) + "..." : wrapped.get(1);
                rows.add("    " + color(TEXT, second));
            }
        }
        return rows;
    }

    private List<String> buildSendStackPane(List<Message> sent) { // used a record here from the record file i made (conversition)
        List<String> rows = initPane("SEND & SENT STACK (LIFO)", "");
        if (sent.isEmpty()) return emptyPane(rows, "No sent messages.");
        int limit = Math.min(sent.size(), 6);
        for (int i = 0; i < limit; i++) {
            Message msg = sent.get(i);
            String marker = (i == 0) ? color(TEAL, " TOP <- [u] ") : color(DIM, "  |         ");
            rows.add(marker + color(BLUE, "[SENT] ") + color(DIM, formatTime(msg.timestamp()) + " ")
                    + color(TEXT, truncate(msg.text().replace('\n', ' '), RIGHT_W - 36)));
            if (i < limit - 1) rows.add(color(BORDER, "  |"));
        }
        return rows;
    }

    private List<String> buildContactsPane(List<User> contacts) {
        List<String> rows = initPane("SAVED RECEIVER IDs", contactsSorted ? "Sorted by msgs" : "");
        if (contacts.isEmpty()) return emptyPane(rows, "No saved IDs.");
        int perPage = 24;
        int totalPages = Math.max(1, (contacts.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        int start = page * perPage;
        int end = Math.min(contacts.size(), start + perPage);
        for (int i = start; i < end; i += 2) {
            String left = color(BLUE, String.format("%2d. ", i + 1)) + color(TEAL, "* ")
                    + color(BOLD + TEXT, contacts.get(i).receiverId());
            String right = (i + 1 < end)
                    ? color(BLUE, String.format("%2d. ", i + 2)) + color(TEAL, "* ")
                            + color(BOLD + TEXT, contacts.get(i + 1).receiverId())
                    : "";
            rows.add(" " + padVisible(left, 33) + right);
        }
        return rows;
    }

    private List<String> buildFavoritesQueuePane(List<Message> favorites) {
        List<String> rows = initPane("FAVORITES QUEUE (FIFO)", "");
        if (favorites.isEmpty()) return emptyPane(rows, "No favorites.");
        int limit = Math.min(favorites.size(), 6);
        for (int i = 0; i < limit; i++) {
            Message msg = favorites.get(i);
            String tag = (i == 0) ? color(CORAL, " FRONT -> ")
                    : (i == favorites.size() - 1 ? color(TEAL, " REAR     ") : color(DIM, "   v      "));
            rows.add(tag + color(BLUE, (i + 1) + ". ") + color(DIM, formatTime(msg.timestamp()) + " ")
                    + color(TEXT, truncate(msg.text().replace('\n', ' '), RIGHT_W - 33)));
            if (i < limit - 1) rows.add(color(DIM, "   v"));
        }
        return rows;
    }

    private List<String> initPane(String title, String hint) {
        List<String> rows = new ArrayList<>();
        rows.add(" " + color(BOLD + TEXT, title) + (hint.isEmpty() ? "" : color(DIM, "  -  " + hint)));
        rows.add(color(BORDER, " " + "-".repeat(RIGHT_W - 2)));
        return rows;
    }

    private List<String> emptyPane(List<String> rows, String msg) {
        rows.add("");
        rows.add("  " + color(MUTED, msg));
        return rows;
    }

    private String renderStatusBadge() {
        if (statusText == null || statusText.isEmpty()) return "";
        return statusError ? color(CORAL, "! " + statusText) : color(TEAL, "+ " + statusText);
    }

    private String renderKeybindFooter() {
        String tabKeys = switch (activeTab) {
            case INBOX -> "[r #] Reply  [f #] Favorite  [v #] View  [n/b] Page";
            case SEND -> "[s] Compose & Send  [u] Undo Last Sent";
            case CONTACTS -> "[a] Save  [m #] Msg  [d #] Del  [f] Search  [s] Sort";
            case FAVORITES -> "[p] Poll Oldest (FIFO)  [v #] View";
        };
        return color(MUTED, tabKeys + "   |   [1-4] Tab  [i] ID  [0] Logout");
    }

    // TERMINAL & TEXT HELPERS

    private <T> T pickByOneBasedIndex(List<T> items, String arg, String promptText) {
        if (items.isEmpty()) { setStatus("List is empty.", true); return null; }
        String raw = arg.isEmpty() ? readLine(color(BLUE, "  " + promptText + ": ")) : arg;
        if (raw == null || raw.isEmpty()) return null;
        try {
            int idx = Integer.parseInt(raw) - 1;
            if (idx >= 0 && idx < items.size()) return items.get(idx);
        } catch (NumberFormatException ignored) {}
        setStatus("Invalid item number.", true);
        return null;
    }

    private String readLine(String promptText) {
        out.print(promptText);
        out.flush();
        return scanner.hasNextLine() ? scanner.nextLine().trim() : null;
    }

    private String readPassword(String promptText) {
        Console console = System.console();
        if (console != null) {
            out.print(promptText);
            out.flush();
            char[] chars = console.readPassword();
            if (chars == null) return null;
            String value = new String(chars);
            Arrays.fill(chars, '\0');
            return value;
        }
        return readLine(promptText);
    }

    private void setAltScreen(boolean on) {
        if (on == altScreenActive) return;
        out.print(on ? "\u001B[?1049h\u001B[?25h" : "\u001B[0m\u001B[?25h\u001B[?1049l");
        out.flush();
        altScreenActive = on;
    }

    private void clearSessionState() { currentUser = null; revealId = false; activeTab = Tab.INBOX; page = 0; contactsSorted = false; }
    private void setStatus(String text, boolean error) { this.statusText = text; this.statusError = error; }

    private void saveSafely() {
        try { fileStorage.saveAll(store); } catch (IOException e) { setStatus("Warning: could not save data to disk.", true); }
    }

    private String formatTime(long ts) { return timeFmt.format(new Date(ts)); }
    private String hline(char l, char m, char r, int w) { return color(BORDER, l + String.valueOf(m).repeat(w) + r); }
    private String fullLine(String content) { return color(BORDER, "|") + padVisible(content, WIDTH - 2) + color(BORDER, "|"); }
    private static String color(String ansi, String text) { return ansi + text + RESET; }

    private static String center(String s, int width) {
        int len = visibleLen(s);
        if (len >= width) return truncateVisible(s, width);
        int left = (width - len) / 2;
        return " ".repeat(left) + s + " ".repeat(width - len - left);
    }

    private static String padVisible(String s, int width) {
        int len = visibleLen(s);
        return len > width ? truncateVisible(s, width) : s + " ".repeat(width - len);
    }

    private static int visibleLen(String s) {
        int len = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\u001B' && i + 1 < s.length() && s.charAt(i + 1) == '[') {
                int m = s.indexOf('m', i);
                if (m != -1) { i = m; continue; }
            }
            len++;
        }
        return len;
    }

    private static String truncateVisible(String s, int max) {
        StringBuilder sb = new StringBuilder(s.length());
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\u001B' && i + 1 < s.length() && s.charAt(i + 1) == '[') {
                int m = s.indexOf('m', i);
                if (m != -1) { sb.append(s, i, m + 1); i = m; continue; }
            }
            if (count >= max) break;
            sb.append(c);
            count++;
        }
        return sb.append(RESET).toString();
    }

    private static String truncate(String s, int max) {
        return (max <= 3 || s.length() <= max) ? s : s.substring(0, max - 3) + "...";
    }

    private static List<String> wrapText(String text, int maxW) {// this guy is a hell on earth 
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty()) { lines.add(""); return lines; }
        for (String paragraph : text.replace("\r", "").split("\n", -1)) {
            if (paragraph.isEmpty()) { lines.add(""); continue; }
            StringBuilder cur = new StringBuilder();
            for (String word : paragraph.split("\\s+")) {
                while (word.length() > maxW) {
                    if (!cur.isEmpty()) { lines.add(cur.toString()); cur.setLength(0); }
                    lines.add(word.substring(0, maxW));
                    word = word.substring(maxW);
                }
                if (cur.isEmpty()) cur.append(word);
                else if (cur.length() + 1 + word.length() <= maxW) cur.append(' ').append(word);
                else { lines.add(cur.toString()); cur.setLength(0); cur.append(word); }
            }
            if (!cur.isEmpty()) lines.add(cur.toString());
        }
        return lines;
    }
}
