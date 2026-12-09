package ui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Queue;
import java.util.Scanner;
import model.Message;
import model.User;
import service.AuthService;
import service.MessagingService;
import service.SocialService;
import storage.DataStore;
import storage.FileStorage;

public class Ui {
    private final DataStore store;
    private final FileStorage fileStorage;
    private final AuthService authService;
    private final MessagingService messagingService;
    private final SocialService socialService;
    private final Scanner scanner;
    private final SimpleDateFormat timeFmt = new SimpleDateFormat("HH:mm");

    private User currentUser;

    public Ui(
            DataStore store,
            FileStorage fileStorage,
            AuthService authService,
            MessagingService messagingService,
            SocialService socialService
    ) {
        this.store = store;
        this.fileStorage = fileStorage;
        this.authService = authService;
        this.messagingService = messagingService;
        this.socialService = socialService;
        this.scanner = new Scanner(System.in, StandardCharsets.UTF_8);
    }

    public void start() {
        boolean running = true;
        while (running) {
            if (currentUser == null) {
                running = showAuthMenu();
            } else {
                showDashboardMenu();
            }
        }
        saveSafely();
        System.out.println("Data saved. Goodbye!");
    }

    // --- AUTH MENU ---

    private boolean showAuthMenu() {
        printHeader("SARAHA ANONYMOUS MESSENGER");
        System.out.println("  [1] Login");
        System.out.println("  [2] Sign Up");
        System.out.println("  [0] Exit");
        printDivider();

        String choice = prompt("Select option");
        switch (choice) {
            case "1" -> handleLogin();
            case "2" -> handleSignUp();
            case "0" -> {
                return false;
            }
            default -> System.out.println("Invalid option.");
        }
        return true;
    }

    private void handleLogin() {
        String username = prompt("Username");
        String password = prompt("Password");

        User user = authService.login(username, password);
        if (user == null) {
            System.out.println("Invalid username or password.");
            return;
        }
        currentUser = user;
        System.out.println("Welcome back, " + currentUser.username() + "!");
    }

    private void handleSignUp() {
        String username = prompt("Choose a username");
        String password = prompt("Choose a password");

        User created = authService.signUp(username, password);
        if (created == null) {
            System.out.println("Sign up failed (username taken or blank fields).");
            return;
        }
        currentUser = created;
        saveSafely();
        System.out.println("Account created! Your public Receiver ID is: " + currentUser.receiverId());
    }

    // --- MAIN DASHBOARD ---

    private void showDashboardMenu() {
        int inboxCount = messagingService.getReceivedInbox(currentUser.hiddenId()).size();
        printHeader("USER: " + currentUser.username() + "  |  MY RECEIVER ID: " + currentUser.receiverId());
        System.out.println("  [1] Send Anonymous Message");
        System.out.println("  [2] Anonymous Inbox (" + inboxCount + " received)");
        System.out.println("  [3] View Thread by Receiver ID");
        System.out.println("  [4] Undo Last Sent Message");
        System.out.println("  [5] Contacts Book");
        System.out.println("  [6] Favorites Queue");
        System.out.println("  [0] Logout");
        printDivider();

        String choice = prompt("Select option");
        switch (choice) {
            case "1" -> handleSendMessage();
            case "2" -> handleAnonymousInbox();
            case "3" -> handleViewThreadByReceiverId();
            case "4" -> handleUndoLastSent();
            case "5" -> handleContactsMenu();
            case "6" -> handleFavoritesMenu();
            case "0" -> {
                saveSafely();
                currentUser = null;
                System.out.println("Logged out.");
            }
            default -> System.out.println("Invalid option.");
        }
    }

    private void handleSendMessage() {
        String targetId = prompt("Recipient Receiver ID");
        User target = authService.findByReceiverId(targetId);
        if (target == null) {
            System.out.println("No user found with Receiver ID: " + targetId);
            return;
        }

        String text = prompt("Anonymous message to " + target.username());
        Message sent = messagingService.sendMessage(currentUser.hiddenId(), targetId, text);
        if (sent == null) {
            System.out.println("Could not send message (empty text or self-messaging).");
            return;
        }

        saveSafely();
        System.out.println("Message sent anonymously!");
    }

    // Displays all incoming anonymous messages without exposing sender identity
    private void handleAnonymousInbox() {
        List<Message> inbox = messagingService.getReceivedInbox(currentUser.hiddenId());

        printHeader("ANONYMOUS INBOX (SENDER IDENTITY HIDDEN)");
        if (inbox.isEmpty()) {
            System.out.println("  (No anonymous messages received yet)");
            printDivider();
            return;
        }

        for (int i = 0; i < inbox.size(); i++) {
            Message msg = inbox.get(i);
            String time = timeFmt.format(new Date(msg.timestamp()));
            System.out.printf("  %d. [ANON] (%s): %s%n", i + 1, time, msg.text());
        }
        printDivider();
        System.out.println("  [1] Reply to a Message");
        System.out.println("  [2] Save a Message to Favorites");
        System.out.println("  [0] Back");

        String action = prompt("Select option");
        if ("1".equals(action)) {
            Message selected = pickMessageFromList(inbox, "Message number to reply to");
            if (selected == null) return;

            String replyText = prompt("Your reply");
            Message reply = messagingService.replyToMessage(currentUser.hiddenId(), selected, replyText);
            if (reply != null) {
                saveSafely();
                System.out.println("Anonymous reply sent!");
            } else {
                System.out.println("Reply cannot be empty.");
            }
        } else if ("2".equals(action)) {
            Message selected = pickMessageFromList(inbox, "Message number to favorite");
            if (selected == null) return;

            if (socialService.addFavorite(currentUser.hiddenId(), selected)) {
                saveSafely();
                System.out.println("Added to Favorites queue.");
            } else {
                System.out.println("Message is already in your Favorites.");
            }
        }
    }

    // Lets the user view a thread with a known Receiver ID without revealing incoming sender identities
    private void handleViewThreadByReceiverId() {
        String targetId = prompt("Enter Recipient Receiver ID");
        User target = authService.findByReceiverId(targetId);
        if (target == null) {
            System.out.println("User not found.");
            return;
        }

        List<Message> messages = messagingService.getConversationMessages(
                currentUser.hiddenId(),
                target.hiddenId()
        );

        printHeader("THREAD WITH RECEIVER ID: " + target.receiverId());
        if (messages.isEmpty()) {
            System.out.println("  (No messages in this thread yet)");
            printDivider();
            return;
        }

        for (int i = 0; i < messages.size(); i++) {
            Message msg = messages.get(i);
            String tag = msg.senderHiddenId().equals(currentUser.hiddenId()) ? "[YOU]" : "[ANON]";
            String time = timeFmt.format(new Date(msg.timestamp()));
            System.out.printf("  %d. %s (%s): %s%n", i + 1, tag, time, msg.text());
        }
        printDivider();

        String favInput = prompt("Enter message number to add to Favorites (or press Enter to go back)");
        if (!favInput.isBlank()) {
            try {
                int index = Integer.parseInt(favInput) - 1;
                if (index >= 0 && index < messages.size()) {
                    if (socialService.addFavorite(currentUser.hiddenId(), messages.get(index))) {
                        saveSafely();
                        System.out.println("Added to Favorites queue.");
                    } else {
                        System.out.println("Message is already in your Favorites.");
                    }
                } else {
                    System.out.println("Invalid message number.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid number.");
            }
        }
    }

    private void handleUndoLastSent() {
        Message undone = messagingService.undoLastSent(currentUser.hiddenId());
        if (undone == null) {
            System.out.println("Nothing to undo.");
            return;
        }
        saveSafely();
        System.out.println("Undid message: \"" + undone.text() + "\"");
    }

    private void handleContactsMenu() {
        printHeader("SAVED CONTACTS");
        List<User> contacts = socialService.getSavedContacts(currentUser.hiddenId());
        if (contacts.isEmpty()) {
            System.out.println("  (No saved contacts)");
        } else {
            for (User c : contacts) {
                System.out.println("  - " + c.username() + "  [Receiver ID: " + c.receiverId() + "]");
            }
        }
        printDivider();
        System.out.println("  [1] Add Contact by Receiver ID");
        System.out.println("  [2] Remove Contact by Receiver ID");
        System.out.println("  [0] Back");

        String choice = prompt("Select option");
        if ("1".equals(choice)) {
            String id = prompt("Receiver ID to add");
            if (socialService.addContactByReceiverId(currentUser.hiddenId(), id)) {
                saveSafely();
                System.out.println("Contact saved.");
            } else {
                System.out.println("Could not add contact (invalid ID, self, or already saved).");
            }
        } else if ("2".equals(choice)) {
            String id = prompt("Receiver ID to remove");
            if (socialService.removeContactByReceiverId(currentUser.hiddenId(), id)) {
                saveSafely();
                System.out.println("Contact removed.");
            } else {
                System.out.println("Contact not found.");
            }
        }
    }

    private void handleFavoritesMenu() {
        printHeader("FAVORITES QUEUE (OLDEST FIRST - FIFO)");
        Queue<Message> favorites = socialService.getAllFavorites(currentUser.hiddenId());
        if (favorites.isEmpty()) {
            System.out.println("  (Favorites queue is empty)");
            printDivider();
            return;
        }

        int i = 1;
        for (Message msg : favorites) {
            System.out.printf("  %d. %s%n", i++, msg.text());
        }
        printDivider();
        System.out.println("  [1] Pop / Remove Oldest Favorite");
        System.out.println("  [0] Back");

        String choice = prompt("Select option");
        if ("1".equals(choice)) {
            Message removed = socialService.pollOldestFavorite(currentUser.hiddenId());
            if (removed != null) {
                saveSafely();
                System.out.println("Removed oldest favorite: \"" + removed.text() + "\"");
            }
        }
    }

    // --- HELPERS ---

    private Message pickMessageFromList(List<Message> messages, String promptLabel) {
        String raw = prompt(promptLabel);
        try {
            int index = Integer.parseInt(raw) - 1;
            if (index >= 0 && index < messages.size()) {
                return messages.get(index);
            }
        } catch (NumberFormatException ignored) {
        }
        System.out.println("Invalid message number.");
        return null;
    }

    private String prompt(String label) {
        System.out.print("> " + label + ": ");
        return scanner.nextLine().trim();
    }

    private void printHeader(String title) {
        System.out.println("\n+------------------------------------------------------+");
        System.out.printf("| %-52s |%n", title);
        System.out.println("+------------------------------------------------------+");
    }

    private void printDivider() {
        System.out.println("+------------------------------------------------------+");
    }

    private void saveSafely() {
        try {
            fileStorage.saveAll(store);
        } catch (IOException e) {
            System.out.println("Warning: Failed to save data to disk (" + e.getMessage() + ")");
        }
    }
}