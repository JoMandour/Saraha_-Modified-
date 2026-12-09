package Storage;


import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import model.Conversation;
import model.Message;
import model.User;

public class DataStore {

    // Dynamic list instead of fixed User[50] , no li,it :)
    private final List<User> users = new ArrayList<>();
    private final LinkedList<Conversation> conversations = new LinkedList<>();
    private final Map<String, Set<String>> contacts = new HashMap<>();

    // Data structures from your commented section (LIFO Undo + FIFO Favorites)
    private final Deque<Message> undoStack = new ArrayDeque<>();
    private final Queue<Message> favoriteQueue = new LinkedList<>();

    // SIGN UP , simple as it is 
    public boolean SignUp(User user) {
        if (user == null) {
            return false;
        }

        // Check for duplicate hiddenId, username, or receiverId using a for loop as i mentyioned it on the group
        for (int i = 0; i < users.size(); i++) {
            User current = users.get(i);
            if (current.hiddenId().equals(user.hiddenId())
                    || current.username().equals(user.username())
                    || current.receiverId().equals(user.receiverId())) {
                return false;
            }
        }

        users.add(user);
        return true;
    }

    // LOGIN 
    public User login(String username, String password) {
        if (username == null || password == null) {
            return null;
        }

        for (int i = 0; i < users.size(); i++) {
            User current = users.get(i);
            if (current.username().equals(username) && current.checkPassword(password)) {
                return current;
            }
        }
        return null;
    }

    // FIND USER
    public User findUser(String username) {
        if (username == null) {
            return null;
        }

        for (int i = 0; i < users.size(); i++) {
            User current = users.get(i);
            if (current.username().equals(username)) {
                return current;
            }
        }
        return null;
    }

    public User findUserByReceiverId(String receiverId) { // by reciver id so it keeps its anynoums status
        if (receiverId == null) {
            return null;
        }

        for (int i = 0; i < users.size(); i++) {
            User current = users.get(i);
            if (current.receiverId().equals(receiverId)) {
                return current;
            }
        }
        return null;
    }

    private User findUserById(String hiddenId) {
        if (hiddenId == null) {
            return null;
        }

        for (int i = 0; i < users.size(); i++) {
            User current = users.get(i);
            if (current.hiddenId().equals(hiddenId)) {
                return current;
            }
        }
        return null;
    }

    // CONVERSATIONS & MESSAGING , pair key here 
    public Conversation findConversation(String pairKey) {
        for (Conversation chat : conversations) {
            if (chat.getPairKey().equals(pairKey)) {
                return chat;
            }
        }
        return null;
    }

    // Sends a message using the recipient's public receiverId to keep anonymity
    public Message sendMessage(String fromUsername, String toReceiverId, String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        User fromUser = findUser(fromUsername);
        User toUser = findUserByReceiverId(toReceiverId);

        // Prevent NullPointerException if sender or receiver is not found , the err also i mentioned
        if (fromUser == null || toUser == null) {
            return null;
        }

        String pairKey = Conversation.createPairKey(fromUser.hiddenId(), toUser.hiddenId());
        Conversation chat = findConversation(pairKey);

        if (chat == null) {
            chat = new Conversation(pairKey);
            conversations.add(chat);
        }

        Message message = new Message(
                UUID.randomUUID().toString(),
                fromUser.hiddenId(),
                toUser.hiddenId(),
                text,
                System.currentTimeMillis()
        );

        // Save the message inside the conversation AND push to undoStack
        chat.addMessage(message);
        undoStack.push(message);

        return message;
    }

    // UNDO LAST MESSAGE , deque lifo
    public boolean undoLastMessage() {
        if (undoStack.isEmpty()) {
            return false;
        }

        Message lastMessage = undoStack.pop();
        String pairKey = Conversation.createPairKey(
                lastMessage.senderHiddenId(),
                lastMessage.receiverHiddenId()
        );

        Conversation chat = findConversation(pairKey);
        if (chat != null) {
            return chat.removeMessage(lastMessage.messageId());
        }
        return false;
    }

    // CONTACTS , الي قولتيلي عليها  , لو مش فاهمها قوليلي بس هي سهلو عموما
    public boolean addContact(String ownerHiddenId, String contactReceiverId) {
        if (findUserById(ownerHiddenId) == null || findUserByReceiverId(contactReceiverId) == null) {
            return false;
        }

        Set<String> userContacts = contacts.get(ownerHiddenId);
        if (userContacts == null) {
            userContacts = new HashSet<>();
            contacts.put(ownerHiddenId, userContacts);
        }

        return userContacts.add(contactReceiverId);
    }

    public Set<String> getContacts(String ownerHiddenId) {
        Set<String> userContacts = contacts.get(ownerHiddenId);
        if (userContacts == null) {
            return new HashSet<>();
        }
        return userContacts;
    }

    // FAVORITES fifo Queue
    public boolean addFavorite(Message message) {
        if (message == null) {
            return false;
        }
        return favoriteQueue.offer(message);
    }

    public Message getNextFavorite() {
        if (favoriteQueue.isEmpty()) {
            return null;
        }
        return favoriteQueue.poll();
    }
}
