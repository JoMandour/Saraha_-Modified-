// So in the first , this is called Three tier architecture... but what does that mean ?
// This means for example here i made a model , servicce and storage or some called data t give each folder its job separetly 
// and we can merge the code together after we done each layer , also very good to use for teams so each one can work freely 

// so first for the model folder it simply act like a box whenever a certain layer want to use a certain data it takes from that box (folder)
package model;

import java.util.ArrayList;
import java.util.List;

public class Conversation {
    private final String pairKey;
    private final List<Message> messages;

    public Conversation (String pairKey) {
        this.pairKey = pairKey;
        this.messages = new ArrayList<>(); // we use this for example to refer to the same chat room not other chat rooms if existed , and stpred in arrays to be hased 
        // code would broke if we removed this and would give null , because pairKey have the same name of its temporary parameter
    }

    public static String createPairKey(String hiddenId1 , String hiddenId2){
        if (hiddenId1.compareTo(hiddenId2)<=0) {
            return(hiddenId1 + ":" + hiddenId2); // كل ال class جه تقريبا عشان يشوف اي id بيجي الاول في ترتيب الحروف زي رقام الجاوس كده مثلا 
        }
        else{
            return(hiddenId2 + ":" + hiddenId1);
        }
        
    }

    public String getPairKey(){ //getter
        return pairKey;
    }
    public List<Message> getMessages(){ //getter
        return messages;
    }

    public void addMessage(Message message) {//Setter
        messages.add(message);
    }
    public boolean removeMessage(String messageId){// Setter
        return messages.removeIf(msg-> msg.messageId().equals(messageId));
    } // السهم ده for loop بس الطريقة دي اقصر بكتير , ابقوا ابحثوا عنها تعرفو اكتر
    //for (Message message){
    //......}

    /* getter is to read data or to return it , while setter should do the change for it
    all of this is done because we had done a private fields */
}
