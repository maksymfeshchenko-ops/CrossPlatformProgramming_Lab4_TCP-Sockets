// PACKAGE
package tcpWork;

import java.io.*;
import java.net.*;
import java.text.*;
import java.util.*;

// ================= USER =================
class User implements Serializable {
    private static final DateFormat dateFormatter = new SimpleDateFormat("dd.MM.yyyy");
    private static final DateFormat dateParser = dateFormatter;

    private String name;
    private String surName;
    private String sex;
    private Date birthday;

    public User() {}

    public User(String name, String surName, String sex, String birthday) {
        this.name = name;
        this.surName = surName;
        this.sex = sex;
        try {
            this.birthday = dateParser.parse(birthday);
        } catch (ParseException e) {
            e.printStackTrace();
        }
    }

    public String toString() {
        return name + " " + surName + " " + sex + " " + dateFormatter.format(birthday);
    }
}

// ================= METRO CARD =================
class MetroCard implements Serializable {
    private String serNum;
    private User usr;
    private String colledge;
    private double balance;

    public String getSerNum() { return serNum; }
    public void setSerNum(String serNum) { this.serNum = serNum; }

    public User getUsr() { return usr; }
    public void setUsr(User usr) { this.usr = usr; }

    public String getColledge() { return colledge; }
    public void setColledge(String colledge) { this.colledge = colledge; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public String toString() {
        return "№: " + serNum + "\nUser: " + usr + "\nColledge: " + colledge + "\nBalance: " + balance;
    }
}

// ================= BANK =================
class MetroCardBank {
    private ArrayList<MetroCard> store = new ArrayList<>();

    public ArrayList<MetroCard> getStore() { return store; }

    public int findMetroCard(String serNum) {
        for (int i = 0; i < store.size(); i++) {
            if (store.get(i).getSerNum().equals(serNum)) return i;
        }
        return -1;
    }

    public void addCard(MetroCard c) { store.add(c); }

    public boolean removeCard(String serNum) {
        int i = findMetroCard(serNum);
        if (i >= 0) {
            store.remove(i);
            return true;
        }
        return false;
    }

    public boolean addMoney(String serNum, double money) {
        int i = findMetroCard(serNum);
        if (i >= 0) {
            store.get(i).setBalance(store.get(i).getBalance() + money);
            return true;
        }
        return false;
    }

    public boolean getMoney(String serNum, double money) {
        int i = findMetroCard(serNum);
        if (i >= 0 && store.get(i).getBalance() >= money) {
            store.get(i).setBalance(store.get(i).getBalance() - money);
            return true;
        }
        return false;
    }
}

// ================= OPERATIONS =================
abstract class CardOperation implements Serializable {}

class StopOperation extends CardOperation {}

class AddMetroCardOperation extends CardOperation {
    private MetroCard crd = new MetroCard();
    public MetroCard getCrd() { return crd; }
}

class AddMoneyOperation extends CardOperation {
    String serNum; double money;
    public AddMoneyOperation(String s, double m) { serNum = s; money = m; }
}

class PayMoneyOperation extends CardOperation {
    String serNum; double money;
    public PayMoneyOperation(String s, double m) { serNum = s; money = m; }
}

class ShowBalanceOperation extends CardOperation {
    String serNum;
    public ShowBalanceOperation(String s) { serNum = s; }
}

class ShowCardInfoOperation extends CardOperation {
    String serNum;
    public ShowCardInfoOperation(String s) { serNum = s; }
}

// ================= CLIENT HANDLER =================
class ClientHandler extends Thread {
    private ObjectInputStream is;
    private ObjectOutputStream os;
    private MetroCardBank bnk;
    private Socket s;
    private boolean work = true;

    public ClientHandler(MetroCardBank bnk, Socket s) throws IOException {
        this.bnk = bnk;
        this.s = s;
        os = new ObjectOutputStream(s.getOutputStream());
        is = new ObjectInputStream(s.getInputStream());
    }

    public void run() {
        try {
            while (work) {
                Object obj = is.readObject();

                if (obj instanceof StopOperation) {
                    work = false;
                    os.writeObject("Disconnected");
                }
                else if (obj instanceof AddMetroCardOperation) {
                    bnk.addCard(((AddMetroCardOperation) obj).getCrd());
                    os.writeObject("Card added");
                }
                else if (obj instanceof AddMoneyOperation) {
                    AddMoneyOperation op = (AddMoneyOperation) obj;
                    os.writeObject(bnk.addMoney(op.serNum, op.money));
                }
                else if (obj instanceof PayMoneyOperation) {
                    PayMoneyOperation op = (PayMoneyOperation) obj;
                    os.writeObject(bnk.getMoney(op.serNum, op.money));
                }
                else if (obj instanceof ShowBalanceOperation) {
                    ShowBalanceOperation op = (ShowBalanceOperation) obj;
                    int i = bnk.findMetroCard(op.serNum);
                    os.writeObject(i >= 0 ? bnk.getStore().get(i).getBalance() : "Not found");
                }
                else if (obj instanceof ShowCardInfoOperation) {
                    ShowCardInfoOperation op = (ShowCardInfoOperation) obj;
                    int i = bnk.findMetroCard(op.serNum);
                    os.writeObject(i >= 0 ? bnk.getStore().get(i).toString() : "Not found");
                }

                os.flush();
            }
            s.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

// ================= SERVER =================
class MetroServer extends Thread {
    private ServerSocket server;
    private MetroCardBank bank = new MetroCardBank();

    public MetroServer(int port) throws IOException {
        server = new ServerSocket(port);
    }

    public void run() {
        System.out.println("Server started");
        try {
            while (true) {
                Socket s = server.accept();
                new ClientHandler(bank, s).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws Exception {
        new MetroServer(7891).start();
    }
}

// ================= CLIENT =================
class Client {
    public static void main(String[] args) throws Exception {
        Socket socket = new Socket("localhost", 7891);
        ObjectOutputStream os = new ObjectOutputStream(socket.getOutputStream());
        ObjectInputStream is = new ObjectInputStream(socket.getInputStream());

        AddMetroCardOperation op = new AddMetroCardOperation();
        op.getCrd().setSerNum("0001");
        op.getCrd().setUsr(new User("Ivan", "Ivanov", "M", "01.01.2000"));
        op.getCrd().setColledge("University");
        op.getCrd().setBalance(50);

        os.writeObject(op); os.flush();
        System.out.println(is.readObject());

        os.writeObject(new AddMoneyOperation("0001", 100)); os.flush();
        System.out.println(is.readObject());

        os.writeObject(new ShowCardInfoOperation("0001")); os.flush();
        System.out.println(is.readObject());

        os.writeObject(new StopOperation()); os.flush();
        socket.close();
    }
}
