package service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import model.Conversation;
import model.Message;
import model.User;
import storage.DataStore;

public class MessagingService {
    private final DataStore store;
    public MessagingService(DataStore store) {
        this.store = store;
    }
    public Message sendMessage(String senderHiddenId, String targetReceiverId, String text) {
        if (senderHiddenId == null || targetReceiverId == null || text == null || text.isBlank()) {
            return null;
        }
        User receiver = store.findByReceiverId(targetReceiverId.trim());
        if (receiver == null || senderHiddenId.equals(receiver.hiddenId())) {
            return null;
        }
        return saveMessage(senderHiddenId, receiver.hiddenId(), text.trim());
    }
    public Message replyToMessage(String replierHiddenId, Message incomingMessage, String text) {
        if (replierHiddenId == null || incomingMessage == null || text == null || text.isBlank()) {
            return null;
        }
        if (!replierHiddenId.equals(incomingMessage.receiverHiddenId())) {
            return null;
        }
        return saveMessage(replierHiddenId, incomingMessage.senderHiddenId(), text.trim());
    }
    public Message undoLastSent(String senderHiddenId) {
        if (senderHiddenId == null) {
            return null;
        }
        Deque<Message> sentStack = store.getSentStack(senderHiddenId);
        if (sentStack.isEmpty()) {
            return null;
        }
        Message lastSent = sentStack.pop();
        store.getOrCreateConversation(lastSent.senderHiddenId(), lastSent.receiverHiddenId())
                .removeMessage(lastSent.messageId());
        return lastSent;
    }
    public List<Message> getConversationMessages(String hiddenId1, String hiddenId2) {
        if (hiddenId1 == null || hiddenId2 == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(store.getOrCreateConversation(hiddenId1, hiddenId2).getMessages());
    }
    public List<Message> getReceivedInbox(String receiverHiddenId) {
        List<Message> result = new ArrayList<>();
        if (receiverHiddenId == null) {
            return result;
        }
        for (Conversation conversation : store.getAllConversations()) {
            for (Message message : conversation.getMessages()) {
                if (receiverHiddenId.equals(message.receiverHiddenId())) {
                    result.add(message);
                }
            }
        }
        result.sort(Comparator.comparingLong(Message::timestamp).reversed());
        return result;
    }
    public List<Message> getSentMessages(String senderHiddenId) {
        if (senderHiddenId == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(store.getSentStack(senderHiddenId));
    }
    public List<Message> getReceivedFrom(String receiverHiddenId, String contactHiddenId) {
        List<Message> result = new ArrayList<>();
        if (receiverHiddenId == null || contactHiddenId == null) {
            return result;
        }
        for (Message message : getConversationMessages(receiverHiddenId, contactHiddenId)) {
            if (contactHiddenId.equals(message.senderHiddenId())
                    && receiverHiddenId.equals(message.receiverHiddenId())) {
                result.add(message);
            }
        }
        result.sort(Comparator.comparingLong(Message::timestamp).reversed());
        return result;
    }
    public int countMessagesWith(String userHiddenId, String contactHiddenId) {
        if (userHiddenId == null || contactHiddenId == null) {
            return 0;
        }
        return getConversationMessages(userHiddenId, contactHiddenId).size();
    }
    private Message saveMessage(String senderHiddenId, String receiverHiddenId, String text) {
        Message message = new Message(
                UUID.randomUUID().toString(),
                senderHiddenId,
                receiverHiddenId,
                text,
                System.currentTimeMillis()
        );
        store.getOrCreateConversation(senderHiddenId, receiverHiddenId).addMessage(message);
        store.getSentStack(senderHiddenId).push(message);
        return message;
    }
}
