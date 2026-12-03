package Storage;

import model.Conversation;
import model.Message;
import model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.LinkedList;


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
public User findUser(String Username) {
    if (Username == null) {
        return null;}
for (int index = 0; index < userCount; index++) {
    if (users[index].username().equals(Username)) {
       return users[index];}
}
    return null; }


// تعرف ال conversetiom 
private LinkedList<Conversation> conversations = new LinkedList<>(); 

// لو موجود بالمقاربنه بال  pairkey

private Conversation findConversation(String pairKey){
for (Conversation chat : conversations) {
if (chat.getPairKey().equals(pairKey)) {
  return chat;
} 
}
  return null ;
}
// لو مش موجود نعمل واحده جدلده
private void addConversation(Conversation chat) {
    conversations.add(chat);
}

//داتا بتاععت االمسدجات

public Message sendMessage(String fromUsername, String toUsername, String text) {
        User fromUser = findUser(fromUsername);
        User toUser = findUser(toUsername);
 

if (fromUser == null || toUser == null) {
    return null;
        }

return message;
 }
}