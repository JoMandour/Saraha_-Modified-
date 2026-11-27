package model;

public record User (String hiddenId, String senderId , String receiverId , String username , String password ){

    public boolean checkPassword(String attempt) {
        return this.password.equals(attempt);
    }

    @Override 
    public final String toString() {
        return username + " " + receiverId;
    }

}
    

