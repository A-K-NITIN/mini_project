package server;

import models.Message;
import crypto.RSAEncryption;
import java.io.*;
import java.net.*;
import java.util.List;

public class ClientHandler implements Runnable {
    private Socket socket;
    private ObjectInputStream input;
    private ObjectOutputStream output;
    private DatabaseManager dbManager;
    private String username;
    private int userId;
    private boolean isRunning;

    public ClientHandler(Socket socket, DatabaseManager dbManager) {
        this.socket = socket;
        this.dbManager = dbManager;
        this.isRunning = true;
        
        try {
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();
            input = new ObjectInputStream(socket.getInputStream());
        } catch (IOException e) {
            System.err.println("Error creating streams: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            while (isRunning) {
                Message message = (Message) input.readObject();
                handleMessage(message);
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Client disconnected: " + (username != null ? username : "Unknown"));
        } finally {
            cleanup();
        }
    }

    private void handleMessage(Message message) {
        switch (message.getType()) {
            case "LOGIN":
                handleLogin(message);
                break;
            case "REGISTER":
                handleRegister(message);
                break;
            case "MESSAGE":
                handleChatMessage(message);
                break;
            case "REQUEST_PUBLIC_KEY":
                handlePublicKeyRequest(message);
                break;
            case "LOGOUT":
                isRunning = false;
                break;
            default:
                System.err.println("Unknown message type: " + message.getType());
        }
    }

    private void handleLogin(Message message) {
        String user = message.getSender();
        String password = message.getContent();
        
        int id = dbManager.authenticateUser(user, password);
        Message response = new Message("LOGIN_RESPONSE");
        
        if (id != -1) {
            this.username = user;
            this.userId = id;
            response.setSuccess(true);
            response.setSender(user);
            
            // Get user's private key for decryption
            String privateKey = dbManager.getPrivateKey(id);
            response.setPrivateKey(privateKey);
            
            ChatServer.addClient(username, this);
            dbManager.addOnlineUser(id, socket.getInetAddress().getHostAddress(), socket.getPort());
            
            System.out.println("User logged in: " + username);
        } else {
            response.setSuccess(false);
            response.setErrorMessage("Invalid username or password");
        }
        
        sendMessage(response);
    }

    private void handleRegister(Message message) {
        String user = message.getSender();
        String password = message.getContent();
        
        // Generate RSA key pair for new user
        RSAEncryption rsa = new RSAEncryption();
        String publicKey = rsa.getPublicKey();
        String privateKey = rsa.getPrivateKey();
        
        boolean success = dbManager.registerUser(user, password, publicKey, privateKey);
        
        Message response = new Message("REGISTER_RESPONSE");
        response.setSuccess(success);
        
        if (success) {
            response.setPublicKey(publicKey);
            response.setPrivateKey(privateKey);
            System.out.println("New user registered: " + user);
        } else {
            response.setErrorMessage("Username already exists");
        }
        
        sendMessage(response);
    }

    private void handleChatMessage(Message message) {
        String receiver = message.getReceiver();
        String encryptedContent = message.getEncryptedContent();
        
        // Save message to database
        int receiverId = dbManager.getUserId(receiver);
        if (receiverId != -1) {
            dbManager.saveMessage(userId, receiverId, encryptedContent);
        }
        
        // Forward message to recipient if online
        ClientHandler recipientHandler = ChatServer.getClient(receiver);
        if (recipientHandler != null) {
            message.setSender(username);
            recipientHandler.sendMessage(message);
            System.out.println("Message forwarded from " + username + " to " + receiver);
        } else {
            // Send notification that user is offline
            Message response = new Message("MESSAGE_STATUS");
            response.setContent("User is offline. Message saved.");
            sendMessage(response);
        }
    }

    private void handlePublicKeyRequest(Message message) {
        String targetUser = message.getReceiver();
        String publicKey = dbManager.getPublicKey(targetUser);
        
        Message response = new Message("PUBLIC_KEY_RESPONSE");
        response.setReceiver(targetUser);
        response.setPublicKey(publicKey);
        response.setSuccess(publicKey != null);
        
        if (publicKey == null) {
            response.setErrorMessage("User not found");
        }
        
        sendMessage(response);
    }

    public void sendUserList(List<String> users) {
        Message message = new Message("USER_LIST");
        message.setContent(String.join(",", users));
        sendMessage(message);
    }

    public synchronized void sendMessage(Message message) {
        try {
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            System.err.println("Error sending message: " + e.getMessage());
        }
    }

    private void cleanup() {
        try {
            if (username != null) {
                ChatServer.removeClient(username);
                dbManager.removeOnlineUser(userId);
                System.out.println("User logged out: " + username);
            }
            
            if (input != null) input.close();
            if (output != null) output.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public String getUsername() {
        return username;
    }
}