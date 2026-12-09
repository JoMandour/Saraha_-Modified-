package service;

import java.util.UUID;
import model.User;
import storage.DataStore;
// Done in style you want :) , simply this file handels authnication , registirations , login , public (reciovberId) 
// And most importantly keeps DataStore Blind 
public class AuthService {
    private final DataStore store;

    public AuthService(DataStore store) {
        this.store = store;
    }

    // Registers a new user with full 36-char (encyription method ) internal IDs and an 8-char public receiverId , remeber record file
    public User signUp(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return null;
        }

        String cleanUsername = username.trim();
        if (store.findByUsername(cleanUsername) != null) {
            return null; // Username already taken , this line is soooo important because edge cases can broke the code
        }

        String hiddenId = UUID.randomUUID().toString();
        String senderId = UUID.randomUUID().toString();
        String receiverId = generateUniqueReceiverId();

        User newUser = new User(hiddenId, senderId, receiverId, cleanUsername, password);
        if (!store.addUser(newUser)) {
            return null;
        }
        return newUser;
    }

    public User login(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        User user = store.findByUsername(username.trim());
        if (user != null && user.checkPassword(password)) {
            return user;
        }
        return null;
    }

    public User findByReceiverId(String receiverId) {
        if (receiverId == null || receiverId.isBlank()) {
            return null;
        }
        return store.findByReceiverId(receiverId.trim());
    }

    // Slices UUID to 8 chars for easy console typing and guarantees no collision
    private String generateUniqueReceiverId() {
        String candidate;
        do {
            candidate = UUID.randomUUID().toString().substring(0, 8);
        } while (store.findByReceiverId(candidate) != null);
        return candidate;
    }
}