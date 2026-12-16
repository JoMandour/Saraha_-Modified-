package service;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import model.Message;
import model.User;
import storage.DataStore;
import java.util.Comparator;
public class SocialService {
    private final DataStore store;
    private record ContactCount(User user, int count) {}
    public SocialService(DataStore store) {
        this.store = store;
    }
    public boolean addContactByReceiverId(String ownerHiddenId, String targetReceiverId) {
        if (ownerHiddenId == null|| targetReceiverId == null || targetReceiverId.isBlank()) {
            return false;
        }
        User owner = store.findByHiddenId(ownerHiddenId);
        User target = store.findByReceiverId(targetReceiverId.trim());
        if (owner == null || target == null) {
            return false;
        }
        if (owner.hiddenId().equals(target.hiddenId())) {
            return false;
        }
        List<Message> conversationMessages = store
                .getOrCreateConversation(owner.hiddenId(), target.hiddenId())
                .getMessages();
        boolean receivedFromTarget = false;
        for (Message message : conversationMessages) {
            if (target.hiddenId().equals(message.senderHiddenId())) {
                receivedFromTarget = true;
                break;
            }
        }
        if (!receivedFromTarget) {
            return false;
        }
        return store.getContacts(ownerHiddenId).add(target.hiddenId());
    }
    public boolean removeContactByReceiverId(String ownerHiddenId, String targetReceiverId) {
        if (ownerHiddenId == null || targetReceiverId == null || targetReceiverId.isBlank()) {
            return false;
        }
        User target = store.findByReceiverId(targetReceiverId.trim());
        if (target == null) {
            return false;
        }
        return store.getContacts(ownerHiddenId).remove(target.hiddenId());
    }
    public List<User> getSavedContacts(String ownerHiddenId) {
        List<User> result = new ArrayList<>();
        if (ownerHiddenId == null) {
            return result;
        }
        for (String contactHiddenId : store.getContacts(ownerHiddenId)) {
            User user = store.findByHiddenId(contactHiddenId);
            if (user != null) {
                result.add(user);
            }
        }
        return result;
    }
    public boolean addFavorite(String userHiddenId, Message message) {
        if (userHiddenId == null || message == null) {
            return false;
        }
        Queue<Message> favorites = store.getFavoritesQueue(userHiddenId);
        for (Message existing : favorites) {
            if (existing.messageId() != null && existing.messageId().equals(message.messageId())) {
                return false;
            }
        }
        return favorites.offer(message);
    }
    public Message pollOldestFavorite(String userHiddenId) {
        if (userHiddenId == null) {
            return null;
        }
        return store.getFavoritesQueue(userHiddenId).poll();
    }
    public Queue<Message> getAllFavorites(String userHiddenId) {
        if (userHiddenId == null) {
            return new ArrayDeque<>();
        }
        return new ArrayDeque<>(store.getFavoritesQueue(userHiddenId));
    }
    public User searchContact(String ownerHiddenId, String keyword) {
        if (ownerHiddenId == null || keyword == null || keyword.isBlank()) {
            return null;
        }
        String normalizedKeyword = keyword.trim();
        for (User contact : getSavedContacts(ownerHiddenId)) {
            if ((contact.username() != null && contact.username().equalsIgnoreCase(normalizedKeyword))
                    || (contact.receiverId() != null && contact.receiverId().equalsIgnoreCase(normalizedKeyword))) {
                return contact;
            }
        }
        return null;
    }
    public List<User> getContactsSortedByMessageCount(String ownerHiddenId) {
        List<User> contacts = getSavedContacts(ownerHiddenId);
        List<ContactCount> counted = new ArrayList<>();
        for (User contact : contacts) {
            int messageCount = store
                    .getOrCreateConversation(ownerHiddenId, contact.hiddenId())
                    .getMessages()
                    .size();
            counted.add(new ContactCount(contact, messageCount));
        }
        counted.sort(Comparator.comparingInt(ContactCount::count)
                .reversed()
                .thenComparing(cc -> cc.user().username(), Comparator.nullsLast(String::compareToIgnoreCase)));
        List<User> sortedContacts = new ArrayList<>();
        for (ContactCount cc : counted) {
            sortedContacts.add(cc.user());
        }
        return sortedContacts;
    }
}
