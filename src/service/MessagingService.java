package service;

import java.util.ArrayList;
import java.util.Collections;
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

        Message message = new Message(
                UUID.randomUUID().toString(),
                sender.hiddenId(),
                receiver.hiddenId(),
                text.trim(),
                System.currentTimeMillis()
        ); // This block of code is like the charachterstic of the meessage 

        // Save to shared conversation room AND push onto senders LIFO undo stack
        Conversation convo = store.getOrCreateConversation(sender.hiddenId(), receiver.hiddenId());
        convo.addMessage(message);
        store.getSentStack(sender.hiddenId()).push(message);

        return message;
    }

    public Message replyToMessage(String replierHiddenId, Message incomingMessage, String text) {
        if (replierHiddenId == null || incomingMessage == null || text == null || text.isBlank()) {
            return null;
        }
        if (!incomingMessage.receiverHiddenId().equals(replierHiddenId)) {
            return null;
        }

        Message reply = new Message(
                UUID.randomUUID().toString(),
                replierHiddenId,
                incomingMessage.senderHiddenId(),
                text.trim(),
                System.currentTimeMillis()
        );

        Conversation convo = store.getOrCreateConversation(replierHiddenId, incomingMessage.senderHiddenId());
        convo.addMessage(reply);
        store.getSentStack(replierHiddenId).push(reply);

        return reply;
    }

    public List<Message> getReceivedInbox(String receiverHiddenId) {
        if (receiverHiddenId == null) {
            return Collections.emptyList();
        }

        List<Message> inbox = new ArrayList<>();
        for (Conversation convo : store.getAllConversations()) {
            for (Message msg : convo.getMessages()) {
                if (msg.receiverHiddenId().equals(receiverHiddenId)) {
                    inbox.add(msg);
                }
            }
        }

        inbox.sort(Comparator.comparingLong(Message::timestamp));
        return inbox;
    }

    // Returns all messages in the thread (Imagine threa like a room for eaxmple ) between two users
    public List<Message> getConversationMessages(String userHiddenId1, String userHiddenId2) {
        if (userHiddenId1 == null || userHiddenId2 == null) {
            return Collections.emptyList();
        }
        Conversation convo = store.getOrCreateConversation(userHiddenId1, userHiddenId2);
        return convo.getMessages();
    }

    // Pops the senders latest message (LIFO) and removes it from the conversation thread
    public Message undoLastSent(String senderHiddenId) {
        if (senderHiddenId == null) {
            return null;
        }

        Deque<Message> sentStack = store.getSentStack(senderHiddenId);
        if (sentStack.isEmpty()) {
            return null;
        }

        Message lastSent = sentStack.pop();
        Conversation convo = store.getOrCreateConversation(
                lastSent.senderHiddenId(),
                lastSent.receiverHiddenId()
        );
        convo.removeMessage(lastSent.messageId());

        return lastSent;
    } // I would try to visualize this process to keep it easy for you ;) , but i hoope i could
}