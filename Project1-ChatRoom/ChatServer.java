import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;

// Main server class
public class ChatServer {
    private static final int PORT = 6666; // Server port number
    // File to store chat history
    private static final String HISTORY_FILE = "chat_history.txt";
    // Store connected clients using ConcurrentHashMap for thread safety
    private static final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    // Store chat history in a thread-safe list
    private static final List<ChatMessage> chatHistory = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        // Load previous chat history
        loadChatHistory();
        
        // Start command console for server admin
        Thread commandThread = new Thread(new ServerCommandHandler());
        commandThread.setDaemon(true);
        commandThread.start();
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.print("Chat Server started on port " + PORT);
            System.out.println();
            System.out.print("Type '#clear-history' to clear chat history");
            System.out.println();
            
            // Accept client connections indefinitely
            while (true) {
                Socket socket = serverSocket.accept();
                // Create and start new client handler for each connection
                ClientHandler clientHandler = new ClientHandler(socket);
                new Thread(clientHandler).start();
            }
        } catch (IOException ex) {
            System.out.print("Server error: " + ex.getMessage());
            System.out.println();
            ex.printStackTrace();
        }
    }
    
    // Load chat history from file
    private static void loadChatHistory() {
        File file = new File(HISTORY_FILE);
        if (!file.exists()) {
            return; // No history file exists yet
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    chatHistory.add(ChatMessage.fromString(line));
                } catch (Exception e) {
                    System.out.print("Error parsing history line: ");
                    System.out.println(e.getMessage());
                }
            }
            System.out.print("Loaded " + chatHistory.size() + " messages from history");
            System.out.println();
        } catch (IOException e) {
            System.out.print("Error loading chat history: ");
            System.out.println(e.getMessage());
        }
    }
    
    // Save chat history to file
    private static void saveChatHistory() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(HISTORY_FILE))) {
            for (ChatMessage message : chatHistory) {
                writer.print(message.toString());
                writer.println();
            }
        } catch (IOException e) {
            System.out.println("Error saving chat history: " + e.getMessage());
        }
    }
    
    // Clear all chat history
    public static void clearChatHistory() {
        // Clear memory records
        chatHistory.clear();
        
        // Clear file
        try (PrintWriter writer = new PrintWriter(new FileWriter(HISTORY_FILE))) {
            System.out.print("Chat history cleared successfully ");
            System.out.println();
        } catch (IOException e) {
            System.out.print("Error clearing chat history: " + e.getMessage());
            System.out.println();
        }
    }

    // Send message to all clients except sender
    public static void broadcastMessage(ChatMessage message) {
        // Track message receivers
        Set<String> receivers = new HashSet<>();
        
        // Send to all clients except sender
        for (Map.Entry<String, ClientHandler> entry : clients.entrySet()) {
            if (!entry.getKey().equals(message.getSenderId())) {
                entry.getValue().sendMessage(message.getFormattedMessage());
                receivers.add(entry.getKey());
            }
        }
        
        // Update receivers list and save to history
        message.setReceivers(receivers);
        chatHistory.add(message);
        saveChatHistory();
    }

    // Register new client and send welcome info
    public static void addClient(String id, ClientHandler client) {
        clients.put(id, client);
        
        // Send current user list to new client
        StringBuilder userList = new StringBuilder("Current users: ");
        if (clients.size() > 1) {
            clients.forEach((clientId, handler) -> {
                if (!clientId.equals(id)) {
                    userList.append(handler.getUsername()).append(" (").append(clientId).append("), ");
                }
            });
            client.sendMessage(userList.substring(0, userList.length() - 2));
        } 
        // Send chat history to new client
        client.sendMessage("::::::Chat History:::::::");
        for (ChatMessage message : chatHistory) {
            client.sendMessage(message.getFormattedMessage());
        }
        client.sendMessage("::::::End of History::::::");
        
        // Notify all users about new client
        ChatMessage joinMessage = new ChatMessage(
            null, 
            "SYSTEM", 
            "User " + client.getUsername() + " (" + id + ") has joined the chat (∠ >ω< )⌒☆",
            new Date()
        );
        broadcastMessage(joinMessage);
    }

    // Remove client when they disconnect
    public static void removeClient(String id) {
        ClientHandler client = clients.remove(id);
        if (client != null) {
            ChatMessage leaveMessage = new ChatMessage(
                null,
                "SYSTEM",
                "User " + client.getUsername() + " (" + id + ") has left the chat <(⌒ω⌒*)",
                new Date()
            );
            broadcastMessage(leaveMessage);
        }
    }

    // Search for messages containing keyword
    public static List<ChatMessage> searchChatHistory(String keyword, boolean isUsername) {
        List<ChatMessage> results = new ArrayList<>();
        for (ChatMessage message : chatHistory) {
            if (isUsername) {
                if (message.getSenderName().toLowerCase().contains(keyword.toLowerCase())) {
                    results.add(message);
                }
            } else {
                if (message.getMessage().toLowerCase().contains(keyword.toLowerCase())) {
                    results.add(message);
                }
            }
        }
        return results;
    }
    
    // Find a specific message by content and sender
    public static ChatMessage findMessage(String content, String senderId) {
        for (ChatMessage message : chatHistory) {
            if (message.getMessage().equals(content) && 
                (senderId == null || senderId.equals(message.getSenderId()))) {
                return message;
            }
        }
        return null;
    }
    
    // Handler for server admin commands
    private static class ServerCommandHandler implements Runnable {
        @Override
        public void run() {
            Scanner scanner = new Scanner(System.in);
            while (true) {
                String command = scanner.nextLine();
                if (command.equalsIgnoreCase("#clear-history")) {
                    clearChatHistory();
                } else {
                    System.out.print("Unknown command. Available: #clear-history");
                    System.out.println();
                }
            }
        }
    }
}

// Class to represent chat messages
class ChatMessage implements Serializable {
    private String senderId;
    private String senderName;
    private String message;
    private Date timestamp;
    private Set<String> receivers;
    
    public ChatMessage(String senderId, String senderName, String message, Date timestamp) {
        this.senderId = senderId;
        this.senderName = senderName;
        this.message = message;
        this.timestamp = timestamp;
        this.receivers = new HashSet<>();
    }
    
    public String getSenderId() {
        return senderId;
    }
    
    public String getSenderName() {
        return senderName;
    }
    
    public String getMessage() {
        return message;
    }
    
    public Set<String> getReceivers() {
        return receivers;
    }
    
    public void setReceivers(Set<String> receivers) {
        this.receivers = new HashSet<>(receivers);
    }
    
    // Format message for display
    public String getFormattedMessage() {
        return "[" + new SimpleDateFormat("HH:mm:ss").format(timestamp) + "] " + 
               senderName + (senderId != null ? " (" + senderId + ")" : "") + ": " + message;
    }
    
    // Convert message to string for storage
    @Override
    public String toString() {
        // Format: senderId|senderName|timestamp|message|receiver1,receiver2,...
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        String receiverStr = String.join(",", receivers);
        return senderId + "|" + senderName + "|" + sdf.format(timestamp) + "|" + message + "|" + receiverStr;
    }
    
    // Create message from storage string
    public static ChatMessage fromString(String str) throws Exception {
        String[] parts = str.split("\\|", 5);
        if (parts.length < 4) {
            throw new IllegalArgumentException("Invalid message format");
        }
        
        String senderId = parts[0].equals("null") ? null : parts[0];
        String senderName = parts[1];
        Date timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(parts[2]);
        String message = parts[3];
        
        ChatMessage chatMessage = new ChatMessage(senderId, senderName, message, timestamp);
        
        if (parts.length > 4 && !parts[4].isEmpty()) {
            Set<String> receivers = new HashSet<>(Arrays.asList(parts[4].split(",")));
            chatMessage.setReceivers(receivers);
        }
        
        return chatMessage;
    }
}

// Handler for each client connection
class ClientHandler implements Runnable {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String id;
    private String username;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        // Generate random 5-digit ID
        this.id = String.format("%05d", new Random().nextInt(100000));
    }

    @Override
    public void run() {
        try {
            // Set up communication channels
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // Get username from client
            out.print("Enter your username:"); 
            out.println();
            username = in.readLine();
            
            // Send assigned ID to client
            out.print("You have been assigned ID: " + id); 
            out.println();
            
            // Register client with server
            ChatServer.addClient(id, this);

            // Process client messages
            String clientMessage;
            while ((clientMessage = in.readLine()) != null) {
                if (clientMessage.equals("#exit")) {
                    // Client wants to disconnect
                    break;
                } else if (clientMessage.startsWith("[print-receiver]:")) {
                    // Handle receiver info request
                    String messageContent = clientMessage.substring("[print-receiver]:".length());
                    ChatMessage foundMessage = ChatServer.findMessage(messageContent, id);
                    
                    if (foundMessage != null) {
                        StringBuilder receiverInfo = new StringBuilder("Receivers of your message \"" + messageContent + "\":\n");
                        if (foundMessage.getReceivers().isEmpty()) {
                            receiverInfo.append("No receivers");
                        } else {
                            for (String receiverId : foundMessage.getReceivers()) {
                                receiverInfo.append("User with ID ").append(receiverId).append("\n");
                            }
                        }
                        out.print(receiverInfo.toString()); 
                        out.println();
                    } else {
                        out.print("Message not found or you are not the sender"); 
                        out.println();
                    }
                } else if (clientMessage.startsWith("#search ")) {
                    // Handle search request
                    String searchQuery = clientMessage.substring("#search ".length());
                    boolean isUsernameSearch = searchQuery.startsWith("@");
                    
                    if (isUsernameSearch) {
                        searchQuery = searchQuery.substring(1); // Remove @ symbol
                    }
                    
                    List<ChatMessage> results = ChatServer.searchChatHistory(searchQuery, isUsernameSearch);
                    
                    out.print("=== Search Results ==="); 
                    out.println();
                    if (results.isEmpty()) {
                        out.print("No results found"); 
                        out.println();
                    } else {
                        for (ChatMessage result : results) {
                            out.println(result.getFormattedMessage());
                        }
                    }
                    out.print("=== End of Results ==="); 
                    out.println();
                } else {
                    // Regular chat message
                    ChatMessage message = new ChatMessage(id, username, clientMessage, new Date());
                    out.print(message.getFormattedMessage()); 
                    out.println();
                    ChatServer.broadcastMessage(message);
                }
            }
        } catch (IOException ex) {
            System.out.println("Error handling client #" + id + ": " + ex.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ex) {
                System.out.println("Couldn't close socket for client #" + id);
            }
            ChatServer.removeClient(id);
        }
    }

    // Send message to this client
    public void sendMessage(String message) {
        out.println(message);
    }

    // Get client's username
    public String getUsername() {
        return username;
    }
    
    // Get client's ID
    public String getId() {
        return id;
    }
}