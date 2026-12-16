package service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import model.Message;
import model.User;
import storage.DataStore;

// HashSet is used to simply store collection of unique elemnt with fast lookup time 
// O(1) , so its very effiecnt and sutiable appoach to use it for contacts
// further more transltae reciverId into hiddenId , also Some nice FIFO , look at the code below
public class SocialService {
    private final DataStore store;

    private record ContactCount(User user, int count) {}

    public SocialService(DataStore store) {
        this.store = store;
    } // See ? the whole arcticture is reapting but ever file serves a certain goal 

    //CONTACTS (HashSet

    // Looks up target by public receiverId and stores their hiddenId in the users contact Set
    public boolean addContactByReceiverId(String ownerHiddenId, String targetReceiverId) {
        if (ownerHiddenId == null || targetReceiverId == null || targetReceiverId.isBlank()) {
            return false;
        }

        User owner = store.findByHiddenId(ownerHiddenId);
        User target = store.findByReceiverId(targetReceiverId.trim());
        if (owner == null || target == null) {
            return false;
        }

        // Prevent adding yourself as a contact , aslo a very edge usecase i mostly remove it in every file
        if (owner.hiddenId().equals(target.hiddenId())) {
            return false;
        }

        // HashSet automatically ignores duplicates and returns false if already added
        return store.getContacts(owner.hiddenId()).add(target.hiddenId());
    }

    public boolean removeContactByReceiverId(String ownerHiddenId, String targetReceiverId) {
        if (ownerHiddenId == null || targetReceiverId == null || targetReceiverId.isBlank()) {
            return false;
        }

        if (store.findByHiddenId(ownerHiddenId) == null) {
            return false;
        }

        User target = store.findByReceiverId(targetReceiverId.trim());
        if (target == null) {
            return false;
        }

        return store.getContacts(ownerHiddenId).remove(target.hiddenId());
    }

    // Resolves stored contact hiddenIds back into User objects for UI display , which the UI would be something very simple 
    public List<User> getSavedContacts(String ownerHiddenId) {
        List<User> result = new ArrayList<>();
        if (ownerHiddenId == null) {
            return result;
        }

        Set<String> contactHiddenIds = store.getContacts(ownerHiddenId);
        for (String contactId : contactHiddenIds) {
            User contactUser = store.findByHiddenId(contactId);
            if (contactUser != null) {
                result.add(contactUser);
            }
        }
        return result;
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

    //FAVORITES (Queue- FIFO)

    // Adds a message to the back of the users favorites queue (prevents duplicate entries)
    public boolean addFavorite(String userHiddenId, Message message) {
        if (userHiddenId == null || message == null || store.findByHiddenId(userHiddenId) == null) {
            return false;
        }

        Queue<Message> favorites = store.getFavoritesQueue(userHiddenId);
        for (Message existing : favorites) {
            if (existing.messageId() != null && existing.messageId().equals(message.messageId())) {
                return false;
            }
        }
        return favorites.offer(message);//  offer insert specifeid elemnt in the queue and in that case its the message 
    }

    // Removes and returns the oldest favorited message (FIFO)
    public Message pollOldestFavorite(String userHiddenId) {
        if (userHiddenId == null || store.findByHiddenId(userHiddenId) == null) {
            return null;
        }
        return store.getFavoritesQueue(userHiddenId).poll();
    }

    public Queue<Message> getAllFavorites(String userHiddenId) {
        if (userHiddenId == null) {
            return new ArrayDeque<>();// this is one is returniing safely 
        }
        return new ArrayDeque<>(store.getFavoritesQueue(userHiddenId));
    }
}