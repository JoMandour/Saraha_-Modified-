package model;

import java.util.ArrayList;
import java.util.List;

public class Conversation {
    private final String pairKey;
    private final List<Message> messages;

    public Conversation (String pairKey) {
        this.pairKey = pairKey;
        this.messages = new ArrayList<>(); // this دي معناها ال {X} الحالي عشان مياخدش قيمة تانية 
    }

    public static String createPairKey(String hiddenId1 , String hiddenId2){
        if (hiddenId1.compareTo(hiddenId2)<=0) {
            return(hiddenId1 + ":" + hiddenId2); // كل ال class جه تقريبا عشان يشوف اي id بيجي الاول في ترتيب الحروف زي رقام الجاوس كده مثلا 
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
    } // السهم ده for loop بس الطريقة دي اقصر بكتير , ابقوا ابحثوا عنها تعرفو اكتر

}
