package storage;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Conversation;
import model.Message;
import model.User;

    // this is mostly a black magic i understood it once and i think i would forget it , i saw an example on github and he litreally  tuped it could summon satan , so yeah :)

public class FileStorage {
// the easiest thing to understand , it just pointsd out to the text files and there folder
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.txt");
    private static final Path MESSAGES_FILE = DATA_DIR.resolve("messages.txt");
    private static final Path CONTACTS_FILE = DATA_DIR.resolve("contacts.txt");
    private static final Path FAVORITES_FILE = DATA_DIR.resolve("favorites.txt");

 // from here until certain line i can not rember in the 40s acts like a public switches   
// so main java just calls those methods not the text
    public void loadAll(DataStore store) throws IOException {
        Files.createDirectories(DATA_DIR); // checks if the data folder exist look at ln 20

        loadUsers(store);
        Map<String, Message> messagesById = loadMessages(store);//load all messages 
        loadContacts(store);// load saved contacts (users from step onme)
        loadFavorites(store, messagesById);// same idea as the past one 
    } // okay now to those nice loaders , rember the java runtime env and java virtual machine 
    // this guy simply loads the compiled .class in the java virtual machine to run them if needed

    public void saveAll(DataStore store) throws IOException {
        Files.createDirectories(DATA_DIR);

        saveUsers(store);
        saveMessages(store);
        saveContacts(store);
        saveFavorites(store);
    }

    

    private void loadUsers(DataStore store) throws IOException {
        if (!Files.exists(USERS_FILE)) return;
/*Those lines and the line before it can be explined as this :
check if the file exist , read every line in the selected fformat , skip blank lines , split on \\ which i litreally to be honest do not figure out whyyyyyyyy then finally rebuild data in the very gentelman DataStore  */
        for (String line : Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;

            String[] parts = line.split("\\|", -1);
            // hiddenId | senderId | receiverId | username | password
            if (parts.length == 5) {
                User user = new User(parts[0], parts[1], parts[2], parts[3], parts[4]);
                store.addUser(user);
            }
        }
    }

    private Map<String, Message> loadMessages(DataStore store) throws IOException {
        Map<String, Message> messagesById = new HashMap<>();
        if (!Files.exists(MESSAGES_FILE)) return messagesById;

        for (String line : Files.readAllLines(MESSAGES_FILE, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;

            String[] parts = line.split("\\|", -1);
            // messageId | senderHiddenId | receiverHiddenId | content | timestamp
            if (parts.length == 5) {
                Message msg = new Message(parts[0], parts[1], parts[2], parts[3], Long.parseLong(parts[4]));

                // Restore message inside its conversation room
                Conversation convo = store.getOrCreateConversation(msg.senderHiddenId(), msg.receiverHiddenId());
                convo.getMessages().add(msg);

                // Restore sender LIFO sent stack (oldest pushed first then newest ends on top) DSA!!!!!!
                store.getSentStack(msg.senderHiddenId()).push(msg);

                // Keep temporary lookup map so loadFavorites() can find this Message object
                messagesById.put(msg.messageId(), msg);
            }
        }
        return messagesById;
    }
// so pretty obvious they take the same idea each with its own varation 
    private void loadContacts(DataStore store) throws IOException {
        if (!Files.exists(CONTACTS_FILE)) return;

        for (String line : Files.readAllLines(CONTACTS_FILE, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;

            String[] parts = line.split("\\|", -1);
            // ownerHiddenId | contactHiddenId
            if (parts.length == 2) {
                if (store.findByHiddenId(parts[0]) != null && store.findByHiddenId(parts[1]) != null) {
                    store.getContacts(parts[0]).add(parts[1]);
                }
            }
        }
    }

    private void loadFavorites(DataStore store, Map<String, Message> messagesById) throws IOException {
        if (!Files.exists(FAVORITES_FILE)) return;

        for (String line : Files.readAllLines(FAVORITES_FILE, StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;

            String[] parts = line.split("\\|", -1);
            // ownerHiddenId | messageId
            if (parts.length == 2) {
                Message msg = messagesById.get(parts[1]);
                if (store.findByHiddenId(parts[0]) != null && msg != null) {
                    store.getFavoritesQueue(parts[0]).add(msg);
                }
            }
        }
    }

// now the savers which SAVESSS :) , so that means it overwrites the recnet state of RAM 
    private void saveUsers(DataStore store) throws IOException {
        List<String> lines = new ArrayList<>();

        for (User user : store.getAllUsers()) {
            lines.add(String.join("|", // this dude is the exact reverse of line.split\\ , also to be honest i know the concept cause its simply the opposite of split and this is join , but idk maybe there is something more effiecent
                    user.hiddenId(),
                    user.senderId(),
                    user.receiverId(),
                    user.username(),
                    user.password()
            ));
        }

        Files.write(USERS_FILE, lines, StandardCharsets.UTF_8);
    }

    private void saveMessages(DataStore store) throws IOException {
        List<String> lines = new ArrayList<>();

        for (Conversation convo : store.getAllConversations()) {
            for (Message msg : convo.getMessages()) {
                lines.add(String.join("|",
                        msg.messageId(),
                        msg.senderHiddenId(),
                        msg.receiverHiddenId(),
                        sanitize(msg.text()),
                        Long.toString(msg.timestamp())
                ));
            }
        }

        Files.write(MESSAGES_FILE, lines, StandardCharsets.UTF_8);
    }

    private void saveContacts(DataStore store) throws IOException {
        List<String> lines = new ArrayList<>();

        for (User user : store.getAllUsers()) {
            for (String contactHiddenId : store.getContacts(user.hiddenId())) {
                lines.add(String.join("|", user.hiddenId(), contactHiddenId));
            }
        }

        Files.write(CONTACTS_FILE, lines, StandardCharsets.UTF_8);
    }

    private void saveFavorites(DataStore store) throws IOException {
        List<String> lines = new ArrayList<>();

        for (User user : store.getAllUsers()) {
            for (Message msg : store.getFavoritesQueue(user.hiddenId())) {
                lines.add(String.join("|", user.hiddenId(), msg.messageId()));
            }
        }

        Files.write(FAVORITES_FILE, lines, StandardCharsets.UTF_8);
    }

    // Replaces any '|' or newlines typed by a user so file columns never break , it can be a n overkill but i saw this line in the depth of stackoverflow
    private String sanitize(String text) {
        return text.replace("|", "/").replace("\n", " ").replace("\r", "");
    }
}