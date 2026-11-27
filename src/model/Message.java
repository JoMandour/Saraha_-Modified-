package model;

public record Message (String messageId , String senderHiddenId ,String receiverHiddenId, String text, long timestamp ){
    @Override
    public final String toString() { 
        return messageId + " " + text + " " + timestamp;
    }
}
    

