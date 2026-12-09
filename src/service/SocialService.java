package service;

import java.util.ArrayList;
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

    public SocialService(DataStore store) {
        this.store = store;
    } // See ? the whole arcticture is reapting but everyone serves a certain goal , 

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
        return store.getContacts(ownerHiddenId).add(target.hiddenId());
    }

    public boolean removeContactByReceiverId(String ownerHiddenId, String targetReceiverId) {
        if (ownerHiddenId == null || targetReceiverId == null) {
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

    //FAVORITES (Queue- FIFO)

    // Adds a message to the back of the users favorites queue (prevents duplicate entries)
    public boolean addFavorite(String userHiddenId, Message message) {
        if (userHiddenId == null || message == null) {
            return false;
        }

        Queue<Message> favorites = store.getFavoritesQueue(userHiddenId);
        for (Message existing : favorites) {
            if (existing.messageId().equals(message.messageId())) {
                return false;
            }
        }
        return favorites.offer(message);
    }

    // Removes and returns the oldest favorited message (FIFO)
    public Message pollOldestFavorite(String userHiddenId) {
        if (userHiddenId == null) {
            return null;
        }
        return store.getFavoritesQueue(userHiddenId).poll();
    }

    public Queue<Message> getAllFavorites(String userHiddenId) {
        return store.getFavoritesQueue(userHiddenId);
    }
}