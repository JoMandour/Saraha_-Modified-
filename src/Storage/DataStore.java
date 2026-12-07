package Storage;

import model.Conversation;
import model.Message;
import model.User;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.LinkedList;
import java.util.UUID;

 public class DataStore  {
   // دي لضافه users 
private User[] users = new User[50];
private int userCount = 0;

// إضافة عسثق جديد
public boolean SignUp(User user) {
 if (user == null || userCount >= users.length) {
     return false;}
 
//عدم تكرار ال id او اسم ال user
for (int index = 0; index < userCount; index++) {
if (users[index].hiddenId().equals(user.hiddenId()) || users[index].username().equals(user.username()))
{
    return false;
}
}
users[userCount] = user;
userCount = userCount + 1;
return true;
}

public User login(String username, String password) {
for (int index = 0; index < userCount; index++) {
    if (users[index].username().equals(username) && users[index].checkPassword(password)) {
       return users[index];
}
 }
    return null;
}

// اياجاد مسخدم بال user 
public User findUser(String Username) {
    if (Username == null) {
        return null;
    }
for (int index = 0; index < userCount; index++) {
    if (users[index].username().equals(Username)) {
       return users[index];}
}
    return null; 
}
// ايجاد ال user بال id
private User findUserById(String hiddenId) {
  for (int index = 0; index < userCount; index++) {

if (users[index].hiddenId().equals(hiddenId)) {
    return users[index];
    }
}
return null;
}



// تعرف ال conversetiom 
private final LinkedList<Conversation> conversations = new LinkedList<>(); 

// لو موجود بالمقاربنه بال  pairkey

private Conversation findConversation(String pairKey){
for (Conversation chat : conversations) {
if (chat.getPairKey().equals(pairKey)) {
  return chat;
} 
}
  return null ;
}

//the contact
private final Map<String, Set<String>> contacts =new HashMap<>();





public Message sendMessage(String fromUsername, String toUsername, String text) {
        User fromUser = findUser(fromUsername);
        User toUser = findUser(toUsername);


 

// Find or create the conversation.
String pairKey = Conversation.createPairKey(fromUser.hiddenId(),toUser.hiddenId()
);
Conversation chat = findConversation(pairKey);
// لو مش موجود نعمل واحده جدلده       
if (chat == null) {
            chat = new Conversation(pairKey);
            conversations.add(chat);
        }

// تجهيز المسدج
Message message = new Message(UUID.randomUUID().toString(),fromUser.hiddenId(),toUser.hiddenId(),text,System.currentTimeMillis()
        );
        return message ;
     } 
    }
   

  /*
//داتا بتاععت االمسدجات
//private Queue<Message> messageQueue = new LinkedList<>();
//private Deque<Message> undoStack = new ArrayDeque<>();

public Message sendMessage(String fromUsername, String toUsername, String text) {
        User fromUser = findUser(fromUsername);
        User toUser = findUser(toUsername);
  
        String pairKey = Conversation.createPairKey(
                fromUser.hiddenId(),
                toUser.hiddenId()
        );



 */