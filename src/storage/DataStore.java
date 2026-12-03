package storage;

import java.util.*;
import model.*;

/*This file simply is a 2 tables sit inside the RAM  one is used as a gloobal index
and the other is per user index , DO NOT FORGET WRITING COMMENTS TO UNDERSTAND AND TRACK THE CODE CLEANLY*/

public class DataStore {
    // Global index i.e the first table 
    private final Map<String, User> usersByUsername = new HashMap<>(); // find users by login and checks if username already taken
    private final Map<String, User> usersByReceiverId = new HashMap<>(); // find a reciver when someone would search for his reciverId
    private final Map<String, User> usersByHiddenId = new HashMap<>(); // this one seems to be a bit tricky but anyway it translate the hiddenId back into user , (would figure it later in the code ):
    private final Map<String, Conversation> conversationsByPairKey = new HashMap<>();

    // Per user i.e the second table 
    private final Map<String, Set<String>> userContacts = new HashMap<>(); // i used set string here because one of its properties it overwrites existing Set , مفيش contact هيتكرر
    private final Map<String, Deque<Message>> userSentStack = new HashMap<>(); // LIFO , .pop now undoes last message sent and iterating prints latest to oldest 
    private final Map<String, Queue<Message>> userFavoritesQueue = new HashMap<>(); // FIFO , .poll now removes the oldest message 

    /* a littile pause on the code i wrote above , first all of this means i am maping (Store) the whole process
    inside a hashmap , also the las 2 lines of code uses Deque for stack and uses Queue for queues and this also is faster than legacy stack class */

    public boolean addUser(User user) {
        if (usersByUsername.containsKey(user.username()) || usersByReceiverId.containsKey(user.receiverId())) return false;
        usersByUsername.put(user.username(), user);
        usersByReceiverId.put(user.receiverId(), user);
        usersByHiddenId.put(user.hiddenId(), user);
        return true;
    } /* يعني ايه الكلام الجميل ده بقا ؟
     من الاخر دي حماية ال id عشوتئي بس ده بيتاكد تاني */

    ////////////////////////////////////////////////////

    public User findByUsername(String username) {
        return usersByUsername.get(username);
    }

    public User findByReceiverId(String receiverId) {
        return usersByReceiverId.get(receiverId);
    }

    public User findByHiddenId(String hiddenId) { // We actually do not search by hidden id here , its like internal search the code does not the peron , useful at certain moments if the hidden id is in the code only 
        return usersByHiddenId.get(hiddenId);
    }

    public Collection<User> getAllUsers() {
        return usersByHiddenId.values();
    }

    public Conversation getOrCreateConversation(String hiddenId1, String hiddenId2) {
        String key = Conversation.createPairKey(hiddenId1, hiddenId2);
        if (!conversationsByPairKey.containsKey(key)) {
            conversationsByPairKey.put(key, new Conversation(key));
        }
        return conversationsByPairKey.get(key); // we use getters in that code t avoid accedintly calling the same paprmeter and the code breaks ;))))))
    }

    public Collection<Conversation> getAllConversations() {
        return conversationsByPairKey.values();
    }

    public Set<String> getContacts(String userHiddenId) {
        if (!userContacts.containsKey(userHiddenId)) {
            userContacts.put(userHiddenId, new HashSet<>());
        }
        return userContacts.get(userHiddenId);
    }

    public Deque<Message> getSentStack(String userHiddenId) {
        if (!userSentStack.containsKey(userHiddenId)) {
            userSentStack.put(userHiddenId, new ArrayDeque<>());
        }
        return userSentStack.get(userHiddenId);
    }

    public Queue<Message> getFavoritesQueue(String userHiddenId) {
        if (!userFavoritesQueue.containsKey(userHiddenId)) {
            userFavoritesQueue.put(userHiddenId, new ArrayDeque<>());
        }
        return userFavoritesQueue.get(userHiddenId);
    }// here and in all files , the statments in if are called (at least by me) guaruds , they check whther the is there is a user have a certian key like for example 
    // is ther is a faviorte message ? if not then use the arrayDeque explained above in the code fats and bla bla bla instead of legacy queue , thats how all those classes work نوقطة
}