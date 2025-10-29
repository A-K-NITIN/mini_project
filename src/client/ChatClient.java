package client;

import models.Message;
import crypto.RSAEncryption;
import java.io.*;
import java.net.*;
import java.util.*;

public class ChatClient {
    private Socket socket;
    private ObjectInputStream input;
    private ObjectOutputStream output;
    private String username;
    private RSAEncryption rsa;
    private ClientGUI gui;
    private Map<String, String> publicKeys; // Store other users' public keys
    private boolean connected;

    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 5000;

    public ChatClient(ClientGUI gui) {
        this.gui = gui;
        this.publicKeys = new HashMap<>();
        this.connected = false;
    }

    // Connect to server
    public boolean connect() {
        try {
            socket = new Socket(SERVER_HOST, SERVER_PORT);
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();
            input = new ObjectInputStream(socket.getInputStream());
            connected = true;
            
            // Start listening thread
            new Thread(new ServerListener()).start();
            
            return true;
        } catch (IOException e) {
            gui.displayMessage("Connection failed: " + e.getMessage());
            return false;
        }
    }

    // Login
    public void login(String username, String password) {
        Message message = new Message("LOGIN");
        message.setSender(username);
        message.setContent(password);
        sendMessage(message);
    }

    // Register
    public void register(String username, String password) {
        Message message = new Message("REGISTER");
        message.setSender(username);
        message.setContent(password);
        sendMessage(message);
    }

    // Send encrypted chat message
    public void sendChatMessage(String receiver, String content) {
        // Request receiver's public key if not cached
        if (!publicKeys.containsKey(receiver)) {
            requestPublicKey(receiver);
            gui.displayMessage("Fetching encryption key...");
            return;
        }

        try {
            // Encrypt message with receiver's public key
            String publicKey = publicKeys.get(receiver);
            String encrypted = rsa.encrypt(content, publicKey);

            Message message = new Message("MESSAGE");
            message.setSender(username);
            message.setReceiver(receiver);
            message.setEncryptedContent(encrypted);
            message.setContent(content); // Keep original for display

            sendMessage(message);
            gui.displayMessage("You -> " + receiver + ": " + content);
        } catch (Exception e) {
            gui.displayMessage("Encryption error: " + e.getMessage());
        }
    }

    // Request public key for a user
    private void requestPublicKey(String username) {
        Message message = new Message("REQUEST_PUBLIC_KEY");
        message.setReceiver(username);
        sendMessage(message);
    }

    // Send message to server
    private synchronized void sendMessage(Message message) {
        try {
            output.writeObject(message);
            output.flush();
        } catch (IOException e) {
            gui.displayMessage("Error sending message: " + e.getMessage());
        }
    }

    // Disconnect from server
    public void disconnect() {
        try {
            if (connected) {
                Message message = new Message("LOGOUT");
                message.setSender(username);
                sendMessage(message);
                
                connected = false;
                if (input != null) input.close();
                if (output != null) output.close();
                if (socket != null) socket.close();
            }
        } catch (IOException e) {
            System.err.println("Disconnect error: " + e.getMessage());
        }
    }

    // Server listener thread
    private class ServerListener implements Runnable {
        @Override
        public void run() {
            try {
                while (connected) {
                    Message message = (Message) input.readObject();
                    handleServerMessage(message);
                }
            } catch (IOException | ClassNotFoundException e) {
                if (connected) {
                    gui.displayMessage("Connection lost: " + e.getMessage());
                }
            }
        }
    }

    // Handle messages from server
    private void handleServerMessage(Message message) {
        switch (message.getType()) {
            case "LOGIN_RESPONSE":
                handleLoginResponse(message);
                break;
            case "REGISTER_RESPONSE":
                handleRegisterResponse(message);
                break;
            case "MESSAGE":
                handleIncomingMessage(message);
                break;
            case "USER_LIST":
                handleUserList(message);
                break;
            case "PUBLIC_KEY_RESPONSE":
                handlePublicKeyResponse(message);
                break;
            case "MESSAGE_STATUS":
                gui.displayMessage("Status: " + message.getContent());
                break;
            default:
                System.err.println("Unknown message type: " + message.getType());
        }
    }

    private void handleLoginResponse(Message message) {
        if (message.isSuccess()) {
            this.username = message.getSender();
            String privateKey = message.getPrivateKey();
            
            // Initialize RSA with user's private key
            String[] parts = privateKey.split(",");
            this.rsa = new RSAEncryption(parts[1] + "," + this.rsa.getE(), privateKey);
            
            gui.onLoginSuccess(username);
            gui.displayMessage("Login successful! Welcome " + username);
        } else {
            gui.displayMessage("Login failed: " + message.getErrorMessage());
            gui.onLoginFailure();
        }
    }

    private void handleRegisterResponse(Message message) {
        if (message.isSuccess()) {
            gui.displayMessage("Registration successful! You can now login.");
            gui.onRegisterSuccess();
        } else {
            gui.displayMessage("Registration failed: " + message.getErrorMessage());
        }
    }

    private void handleIncomingMessage(Message message) {
        try {
            String sender = message.getSender();
            String encrypted = message.getEncryptedContent();
            
            // Decrypt message using our private key
            String decrypted = rsa.decrypt(encrypted);
            
            if (decrypted != null) {
                gui.displayMessage(sender + " -> You: " + decrypted);
            } else {
                gui.displayMessage(sender + " -> You: [Decryption failed]");
            }
        } catch (Exception e) {
            gui.displayMessage("Error receiving message: " + e.getMessage());
        }
    }

    private void handleUserList(Message message) {
        String content = message.getContent();
        if (content != null && !content.isEmpty()) {
            String[] users = content.split(",");
            List<String> userList = new ArrayList<>();
            for (String user : users) {
                if (!user.equals(username)) {
                    userList.add(user);
                }
            }
            gui.updateUserList(userList);
        }
    }

    private void handlePublicKeyResponse(Message message) {
        if (message.isSuccess()) {
            String user = message.getReceiver();
            String publicKey = message.getPublicKey();
            publicKeys.put(user, publicKey);
            gui.displayMessage("Encryption key received for " + user);
        } else {
            gui.displayMessage("Error: " + message.getErrorMessage());
        }
    }

    public String getUsername() {
        return username;
    }

    public boolean isConnected() {
        return connected;
    }
}