package server;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer {
    private static final int PORT = 5000;
    private static Map<String, ClientHandler> onlineClients = new ConcurrentHashMap<>();
    private static DatabaseManager dbManager;

    public static void main(String[] args) {
        System.out.println("Starting Secure Chat Server...");
        dbManager = new DatabaseManager();
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server is listening on port " + PORT);
            
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected: " + socket.getInetAddress().getHostAddress());
                
                ClientHandler clientHandler = new ClientHandler(socket, dbManager);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        } finally {
            dbManager.close();
        }
    }

    // Add client to online list
    public static synchronized void addClient(String username, ClientHandler handler) {
        onlineClients.put(username, handler);
        broadcastUserList();
    }

    // Remove client from online list
    public static synchronized void removeClient(String username) {
        onlineClients.remove(username);
        broadcastUserList();
    }

    // Get client handler by username
    public static ClientHandler getClient(String username) {
        return onlineClients.get(username);
    }

    // Broadcast updated user list to all clients
    private static void broadcastUserList() {
        List<String> userList = new ArrayList<>(onlineClients.keySet());
        for (ClientHandler client : onlineClients.values()) {
            client.sendUserList(userList);
        }
    }

    // Get all online clients
    public static Set<String> getOnlineUsers() {
        return onlineClients.keySet();
    }
}