import java.io.IOException;
import service.AuthService;
import service.MessagingService;
import service.SocialService;
import storage.DataStore;
import storage.FileStorage;
import ui.Ui;

public class Main {
    public static void main(String[] args) {
        DataStore store = new DataStore();
        FileStorage fileStorage = new FileStorage();

        try {
            fileStorage.loadAll(store);
        } catch (IOException e) {
            System.out.println("Warning: Could not load saved data (" + e.getMessage() + ")");
        }

        AuthService authService = new AuthService(store);
        MessagingService messagingService = new MessagingService(store);
        SocialService socialService = new SocialService(store);

        Ui ui = new Ui(store, fileStorage, authService, messagingService, socialService);
        ui.start();
    }
}