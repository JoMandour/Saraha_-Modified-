package service;

public class Contact {
    //attributes for only the user
    private String userId;
    private String userName;
    private int messageCount;

    public Contact(String UserId, String UserName, int MessageCount) {
        this.userId = UserId  ;
        this.userName = UserName  ;
        this.messageCount =  MessageCount ;
        
    }

    public String getUserId() {
        return userId ;
    }

    public String getUserName() {
        return userName;
    }

    public int getMessageCount() {
        return messageCount ;
    }
}
