package crypto;

import java.io.*;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

public class KeyManager {
    private static final String KEY_DIRECTORY = "keys/";
    private Map<String, String> publicKeys;
    private Map<String, String> privateKeys;

    public KeyManager() {
        this.publicKeys = new HashMap<>();
        this.privateKeys = new HashMap<>();
        createKeyDirectory();
    }

    // Create directory for storing keys
    private void createKeyDirectory() {
        try {
            Path path = Paths.get(KEY_DIRECTORY);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                System.out.println("Key directory created: " + KEY_DIRECTORY);
            }
        } catch (IOException e) {
            System.err.println("Error creating key directory: " + e.getMessage());
        }
    }

    // Save public key to file
    public boolean savePublicKey(String username, String publicKey) {
        try {
            String filename = KEY_DIRECTORY + username + "_public.key";
            Files.write(Paths.get(filename), publicKey.getBytes());
            publicKeys.put(username, publicKey);
            System.out.println("Public key saved for: " + username);
            return true;
        } catch (IOException e) {
            System.err.println("Error saving public key: " + e.getMessage());
            return false;
        }
    }

    // Save private key to file
    public boolean savePrivateKey(String username, String privateKey) {
        try {
            String filename = KEY_DIRECTORY + username + "_private.key";
            Files.write(Paths.get(filename), privateKey.getBytes());
            privateKeys.put(username, privateKey);
            System.out.println("Private key saved for: " + username);
            return true;
        } catch (IOException e) {
            System.err.println("Error saving private key: " + e.getMessage());
            return false;
        }
    }

    // Load public key from file
    public String loadPublicKey(String username) {
        // Check cache first
        if (publicKeys.containsKey(username)) {
            return publicKeys.get(username);
        }

        try {
            String filename = KEY_DIRECTORY + username + "_public.key";
            Path path = Paths.get(filename);
            if (Files.exists(path)) {
                String key = new String(Files.readAllBytes(path));
                publicKeys.put(username, key);
                return key;
            }
        } catch (IOException e) {
            System.err.println("Error loading public key: " + e.getMessage());
        }
        return null;
    }

    // Load private key from file
    public String loadPrivateKey(String username) {
        // Check cache first
        if (privateKeys.containsKey(username)) {
            return privateKeys.get(username);
        }

        try {
            String filename = KEY_DIRECTORY + username + "_private.key";
            Path path = Paths.get(filename);
            if (Files.exists(path)) {
                String key = new String(Files.readAllBytes(path));
                privateKeys.put(username, key);
                return key;
            }
        } catch (IOException e) {
            System.err.println("Error loading private key: " + e.getMessage());
        }
        return null;
    }

    // Save key pair (both public and private)
    public boolean saveKeyPair(String username, String publicKey, String privateKey) {
        boolean publicSaved = savePublicKey(username, publicKey);
        boolean privateSaved = savePrivateKey(username, privateKey);
        return publicSaved && privateSaved;
    }

    // Delete user's keys
    public boolean deleteKeys(String username) {
        try {
            String publicFile = KEY_DIRECTORY + username + "_public.key";
            String privateFile = KEY_DIRECTORY + username + "_private.key";
            
            Files.deleteIfExists(Paths.get(publicFile));
            Files.deleteIfExists(Paths.get(privateFile));
            
            publicKeys.remove(username);
            privateKeys.remove(username);
            
            System.out.println("Keys deleted for: " + username);
            return true;
        } catch (IOException e) {
            System.err.println("Error deleting keys: " + e.getMessage());
            return false;
        }
    }

    // Check if user has keys stored
    public boolean hasKeys(String username) {
        String publicFile = KEY_DIRECTORY + username + "_public.key";
        String privateFile = KEY_DIRECTORY + username + "_private.key";
        return Files.exists(Paths.get(publicFile)) && 
               Files.exists(Paths.get(privateFile));
    }

    // Export public key as Base64 string
    public String exportPublicKey(String username) {
        String key = loadPublicKey(username);
        if (key != null) {
            return java.util.Base64.getEncoder().encodeToString(key.getBytes());
        }
        return null;
    }

    // Import public key from Base64 string
    public boolean importPublicKey(String username, String base64Key) {
        try {
            byte[] decoded = java.util.Base64.getDecoder().decode(base64Key);
            String key = new String(decoded);
            return savePublicKey(username, key);
        } catch (Exception e) {
            System.err.println("Error importing public key: " + e.getMessage());
            return false;
        }
    }

    // Clear all cached keys (not files)
    public void clearCache() {
        publicKeys.clear();
        privateKeys.clear();
        System.out.println("Key cache cleared");
    }

    // Get all stored usernames
    public String[] getAllStoredUsers() {
        File keyDir = new File(KEY_DIRECTORY);
        if (!keyDir.exists() || !keyDir.isDirectory()) {
            return new String[0];
        }

        File[] files = keyDir.listFiles((dir, name) -> name.endsWith("_public.key"));
        if (files == null) {
            return new String[0];
        }

        String[] usernames = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            String filename = files[i].getName();
            usernames[i] = filename.substring(0, filename.indexOf("_public.key"));
        }
        return usernames;
    }

    // Backup keys to a specific location
    public boolean backupKeys(String username, String backupPath) {
        try {
            Path backupDir = Paths.get(backupPath);
            if (!Files.exists(backupDir)) {
                Files.createDirectories(backupDir);
            }

            String publicFile = KEY_DIRECTORY + username + "_public.key";
            String privateFile = KEY_DIRECTORY + username + "_private.key";

            Files.copy(Paths.get(publicFile), 
                      Paths.get(backupPath, username + "_public.key"),
                      StandardCopyOption.REPLACE_EXISTING);
            Files.copy(Paths.get(privateFile), 
                      Paths.get(backupPath, username + "_private.key"),
                      StandardCopyOption.REPLACE_EXISTING);

            System.out.println("Keys backed up for: " + username);
            return true;
        } catch (IOException e) {
            System.err.println("Error backing up keys: " + e.getMessage());
            return false;
        }
    }

    // Restore keys from backup
    public boolean restoreKeys(String username, String backupPath) {
        try {
            String publicBackup = backupPath + "/" + username + "_public.key";
            String privateBackup = backupPath + "/" + username + "_private.key";

            String publicDest = KEY_DIRECTORY + username + "_public.key";
            String privateDest = KEY_DIRECTORY + username + "_private.key";

            Files.copy(Paths.get(publicBackup), Paths.get(publicDest),
                      StandardCopyOption.REPLACE_EXISTING);
            Files.copy(Paths.get(privateBackup), Paths.get(privateDest),
                      StandardCopyOption.REPLACE_EXISTING);

            System.out.println("Keys restored for: " + username);
            return true;
        } catch (IOException e) {
            System.err.println("Error restoring keys: " + e.getMessage());
            return false;
        }
    }

    // Get key file size
    public long getKeyFileSize(String username, boolean isPublic) {
        try {
            String filename = KEY_DIRECTORY + username + 
                            (isPublic ? "_public.key" : "_private.key");
            return Files.size(Paths.get(filename));
        } catch (IOException e) {
            return -1;
        }
    }

    // Verify key integrity
    public boolean verifyKeys(String username) {
        String publicKey = loadPublicKey(username);
        String privateKey = loadPrivateKey(username);
        
        if (publicKey == null || privateKey == null) {
            return false;
        }

        // Check if keys have valid format
        return publicKey.contains(",") && privateKey.contains(",");
    }
}