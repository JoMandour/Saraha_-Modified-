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

// this file the annynoums mesages sent by who? the reciverId and keep
//Converstion and userSentStack synchonrized , also some LIFO , check the code below
public class MessagingService {
    private final DataStore store;

    public MessagingService(DataStore store) {
        this.store = store;
    } // This means it uses for example this chat room not or any oher room , its important , and mostly used 
    // to avoid confusion , it can be removed but do not try :)

    // Sends an anonymous message using the recipients public receiverId (This is better to separate the logic in the service file)
    public Message sendMessage(String senderHiddenId, String targetReceiverId, String text) {
        if (senderHiddenId == null || targetReceiverId == null || text == null || text.isBlank()) {
            return null;
        }

        User sender = store.findByHiddenId(senderHiddenId);
        User receiver = store.findByReceiverId(targetReceiverId.trim());
        if (sender == null || receiver == null) {
            return null;
        }

        // Prevent messaging yourself , edge cases which i hate 
        if (sender.hiddenId().equals(receiver.hiddenId())) {
            return null;
        }

        return saveMessage(sender.hiddenId(), receiver.hiddenId(), text.trim());
    }

    public Message replyToMessage(String replierHiddenId, Message incomingMessage, String text) {
        if (replierHiddenId == null || incomingMessage == null || text == null || text.isBlank()) {
            return null;
        }

        User replier = store.findByHiddenId(replierHiddenId);
        if (replier == null || !replier.hiddenId().equals(incomingMessage.receiverHiddenId())) {
            return null;
        }

        return saveMessage(replier.hiddenId(), incomingMessage.senderHiddenId(), text.trim());
    }

    // Pops the senders latest message (LIFO) and removes it from the conversation thread
    public Message undoLastSent(String senderHiddenId) {
        if (senderHiddenId == null || store.findByHiddenId(senderHiddenId) == null) {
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
    } // I would try to visualize this process to keep it easy for you ;) , but i hoope i could

    // Returns all messages in the thread (Imagine threa like a room for eaxmple ) between two users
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
        ); // This block of code is like the charachterstic of the meessage 

        // Save to shared conversation room AND push onto senders LIFO undo stack
        Conversation convo = store.getOrCreateConversation(senderHiddenId, receiverHiddenId);
        convo.addMessage(message);
        store.getSentStack(senderHiddenId).push(message);

        return message;
    }
}