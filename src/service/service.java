package service;




import model.Conversation;
import model.Message;
import model.User;

//import java.util.ArrayDeque;
import java.util.ArrayList;
//import java.util.Deque;
import java.util.List;
//import java.util.Map;
import java.util.Queue;
//import java.util.Set;
import java.util.Stack;
import java.util.LinkedList;
import java.util.UUID;

public class service {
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

// login class
public User login(String username, String password) {
for (int index = 0; index < userCount; index++) {
    if (users[index].username().equals(username) && users[index].checkPassword(password)) {
       return users[index];
}
 }
    return null;
}

// اياجاد مسخدم بال user 
public User findUserbyUsername(String Username) {
    if (Username == null) {
        return null;
    }
for (int index = 0; index < userCount; index++) {
    if (users[index].username().equals(Username)) {
       return users[index];}
}
    return null; 
}

// add to contact 

private String[][] contacts = new String[50][50];
private int[] contactCount = new int[50];

// ال requirments يتاعت ال contact
  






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

public Message sendMessage(String fromUsername, String toUsername, String text) {
        User fromUser = findUserbyUsername(fromUsername);
        User toUser = findUserbyUsername(toUsername);
        
if (fromUser == null || toUser == null) {
    return null;

 
}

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
Message message = new Message(UUID.randomUUID()
.toString(),fromUser.hiddenId(),toUser.hiddenId(),
text,System.currentTimeMillis()
        );
          chat.addMessage(message);
          messages.push(message);
          return message ;

 } 
// نشيل اخؤ مسدج
 public Message undoLastMessage() {
if (messages.isEmpty()) {
        return null;
    }

    Message lastMessage = messages.pop();

    String pairKey = Conversation.createPairKey(
        lastMessage.senderHiddenId(),
        lastMessage.receiverHiddenId()
    );

    Conversation chat = findConversation(pairKey);

    if (chat != null) {
        chat.removeMessage(lastMessage.messageId());
    }
// 
    return lastMessage;
}
private final Stack<Message> messages = new Stack<>();


// view all the sent messages from latest to oldest.
public List<Message> viewSentMessages(String username) {

    User user = findUserbyUsername(username);

    List<Message> sentMessages = new ArrayList<>();

    if (user == null) {
        return sentMessages;
    }

    for (int i = messages.size() - 1; i >= 0; i--) {

        Message message = messages.get(i);

        if (message.senderHiddenId().equals(user.hiddenId())) {
            sentMessages.add(message);
        }
    }

    return sentMessages;
}
 // favs 
// 5خ عدد اليوزر
private Queue<Message>[] favorite = new Queue[50];


public void addFavorite(int index, Message message) {
    if (favorite[index] == null) {
        favorite[index] = new LinkedList<>();
    }
    favorite[index].offer(message);
}

// remove the last
public Message removeOldestFavorite(int index) {
    if (favorite[index] == null) {
        return null;
    }
    return favorite[index].poll();
}

// عرص اللسته كلها
public Queue<Message> viewFavorites(int index) {
    if (favorite[index] == null) {
        favorite[index] = new LinkedList<>();
    }
    return favorite[index];
}
}

