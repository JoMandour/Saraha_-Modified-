import model.*;
import storage.*;

public class Main {
    public static void main(String[] args) {
        try {
            FileStorage storage = new FileStorage();

            // 1. Create Store #1 and add sample data in RAM
            DataStore store1 = new DataStore();
            User u1 = new User("h-1", "s-1", "r-100", "youssef", "pass123");
            User u2 = new User("h-2", "s-2", "r-200", "ahmed", "secret9");
            store1.addUser(u1);
            store1.addUser(u2);

            // Include a '|' in the message text to test sanitize()
            Message msg = new Message("m-1", "h-1", "h-2", "Hello | Team!", System.currentTimeMillis());
            store1.getOrCreateConversation("h-1", "h-2").getMessages().add(msg);
            store1.getSentStack("h-1").push(msg);
            store1.getContacts("h-1").add("h-2");
            store1.getFavoritesQueue("h-2").add(msg);

            // 2. Save everything to data/*.txt
            storage.saveAll(store1);
            System.out.println("Saved to disk!");

            // 3. Create a completely empty Store #2 and load from disk
            DataStore store2 = new DataStore();
            storage.loadAll(store2);
            System.out.println("Loaded from disk!\n");

            // 4. Verify all 4 structures survived the round trip
            System.out.println("User lookup: " + store2.findByReceiverId("r-100").username());
            System.out.println("Convo msg:   " + store2.getOrCreateConversation("h-1", "h-2").getMessages().get(0).text());
            System.out.println("Sent stack:  " + store2.getSentStack("h-1").peek().messageId());
            System.out.println("Contacts:    " + store2.getContacts("h-1"));
            System.out.println("Favorites:   " + store2.getFavoritesQueue("h-2").peek().text());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}