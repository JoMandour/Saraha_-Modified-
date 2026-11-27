package model;

import java.util.ArrayList;
import java.util.List;

public class Conversation {
    private final String pairKey;
    private final List<Message> messages;

    public Conversation (String pairKey) {
        this.pairKey = pairKey;
        this.messages = new ArrayList<>();
    }

    public static String createPairKey(String hiddenId1 , String hiddenId2){
        if (hiddenId1.compareTo(hiddenId2)<=0) {
            return(hiddenId1 + ":" + hiddenId2);
        }
        else{
            return(hiddenId2 + ":" + hiddenId1);
        }
        
    }

    public String getPairKey(){ 
        return pairKey;
    }
    public List<Message> getMessages(){ 
        return messages;
    }

    public void addMessage(Message message) {
        messages.add(message);
    }
    public boolean removeMessage(String messageId){
        return messages.removeIf(msg-> msg.messageId().equals(messageId));
    }

}
