package service; 
import model.*;
import java.util.*;
import java.util.stream.Collectors;
// كلاس يمثل جهة الاتصال
class Contact {
    private String name;
    private String userId;
    private int messageCount;

    public Contact(String name, String userId, int messageCount) {
        this.name = name;
        this.userId = userId;
        this.messageCount = messageCount;
    }

    public String getName() {
        return name;
    }

    public String getuserId() {
        return userId;
    }

    public int getMessageCount() {
        return messageCount;
    }

    public void setMessageCount(int messageCount) {
        this.messageCount = messageCount;
    }

    @Override
    public String toString() {
        return String.format("%-10s | %-12s | Messages: %d", name, userId, messageCount);
    }
}

public class ContactService {

    private List<Contact> contacts = new ArrayList<>();

    public boolean addContact(Contact newContact) {
        if (newContact == null || newContact.getuserId() == null || newContact.getuserId().isEmpty()) {
            System.out.println("خطأ: بيانات جهة الاتصال غير صحيحة.");
            return false;
        }

        boolean exists = contacts.stream()
                .anyMatch(c -> c.getuserId().equals(newContact.getuserId()));

        if (exists) {
            System.out.println("لم تتم الإضافة: الرقم " + newContact.getuserId() + " موجود بالفعل.");
            return false;
        }

        contacts.add(newContact);
        System.out.println("تمت إضافة جهة الاتصال: " + newContact.getName());
        return true;
    }

    // 2) حذف جهة اتصال باستخدام رقم الهاتف
    public boolean removeContact(String userId) {
        boolean removed = contacts.removeIf(c -> c.getuserId().equals(userId));
        if (removed) {
            System.out.println("تم حذف جهة الاتصال صاحبة الرقم: " + userId);
        } else {
            System.out.println("لم يتم العثور على جهة اتصال بهذا الرقم: " + userId);
        }
        return removed;
    }

    // 3) البحث عن جهة اتصال بالاسم أو برقم الهاتف
    public Contact searchContact(String query) {
        return contacts.stream()
                .filter(c -> c.getName().equalsIgnoreCase(query) || c.getuserId().equals(query))
                .findFirst()
                .orElse(null);
    }

    // 4) ترتيب جهات الاتصال حسب عدد الرسائل (تنازليًا: الأكثر رسائل أولًا)
    public List<Contact> sortByMessageCount() {
        return contacts.stream()
                .sorted(Comparator.comparingInt(Contact::getMessageCount).reversed())
                .collect(Collectors.toList());
    }

    public List<Contact> getAllContacts() {
        return contacts;
    }
}

    