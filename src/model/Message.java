package model;

public record Message (String messageId , String senderHiddenId ,String receiverHiddenId, String text, long timestamp ){
    @Override
    public final String toString() { 
        return messageId + " " + text + " " + timestamp;
    }
} // ده ملق اسمه record ده بيخزن حجات ثابتة مش بتتغير immutable , و ال return دي للقيم الي ممكن تظهر عادي عشان مفيش حاجة سرية تبان
    

