import model.Conversation;
import model.Message;
import model.User;

public class Main {
    public static void main(String[] args) {
        // Create two users (aida and Bob)
        User aida = new User("hid-101", "snd-aaa", "rcv-111", "عايدة نصر", "pass123");
        User bob  = new User("hid-202", "snd-bbb", "rcv-222", "bob", "secret456");

        System.out.println("=== 1. PRIVACY CHECK (User.toString) ===");
        System.out.println("Aida public profile: " + aida);
        System.out.println("Bob public profile:  " + bob);

        // عايدة نصر logs in and opens a chat with Bob
        System.out.println("\n=== 2. AIDA LOGS IN & SENDS MESSAGE ===");
        System.out.println("Aida wrong password check: " + aida.checkPassword("wrong"));
        System.out.println("Aida right password check: " + aida.checkPassword("pass123"));

        String aidaKey = Conversation.createPairKey(aida.hiddenId(), bob.hiddenId());
        Conversation chatRoom = new Conversation(aidaKey);

        Message msg1 = new Message("m-1", aida.hiddenId(), bob.hiddenId(), "Hey Bob, guess who this is!", System.currentTimeMillis());
        chatRoom.addMessage(msg1);
        System.out.println("Aida sent a message. Room key: " + chatRoom.getPairKey());

        // Switch seats to Bob's session
        System.out.println("\n=== 3. BOB LOGS IN, READS & REPLIES ===");
        System.out.println("Bob login check: " + bob.checkPassword("secret456"));

        String bobKey = Conversation.createPairKey(bob.hiddenId(), aida.hiddenId());
        System.out.println("Both users generated the exact same room key: " + aidaKey.equals(bobKey));

        System.out.println("Bob reads inbox:");
        for (Message m : chatRoom.getMessages()) {
            System.out.println("  -> " + m);
        }

        Message msg2 = new Message("m-2", bob.hiddenId(), aida.hiddenId(), "No idea, give me a hint!", System.currentTimeMillis());
        chatRoom.addMessage(msg2);

        // Verify full thread & test Undo
        System.out.println("\n=== 4. FULL THREAD & UNDO TEST ===");
        System.out.println("Messages in thread before undo: " + chatRoom.getMessages().size());
        for (Message m : chatRoom.getMessages()) {
            System.out.println("  -> " + m);
        }

        boolean undone = chatRoom.removeMessage("m-2");
        boolean fakeUndo = chatRoom.removeMessage("m-999");
        System.out.println("Bob undid his last message: " + undone);
        System.out.println("Undo non-existent message:  " + fakeUndo);
        System.out.println("Messages in thread after undo:  " + chatRoom.getMessages().size());
    }

    // ده smoke test هيتمسح انا عملته بس اتأكد الدنيا ماشية ازاي و عملتع بال ai عشان مش هطبع كل ده
}