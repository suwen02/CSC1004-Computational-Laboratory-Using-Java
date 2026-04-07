import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class ChatClient {
    // Network connection components
    private Socket connection;
    private BufferedReader in;
    private PrintWriter out;
    
    // User details
    private String user;
    private String I;
    
    // Configuration constants
    private static final String CONVERSATION_LOG = "chat_log_local.txt";
    
    public ChatClient(String serverAddress, int port) throws IOException {
        // Establish network connection
        connection = new Socket(serverAddress, port);
        
        // Create communication channels
        in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
        out = new PrintWriter(connection.getOutputStream(), true);
    }
    
    public void launch() {
        try {
            // Display connection confirmation
            System.out.print("Connected to chat server.");
            System.out.println();
            
            // Process initial server communication
            String response = in.readLine();
            System.out.print(response);
            System.out.println();
            
            // Handle user registration
            Scanner input = new Scanner(System.in);
            user = input.nextLine();
            out.println(user);
            
            // Process server response with user ID
            response = in.readLine();
            System.out.print(response);
            System.out.println();
            
            // Extract user identifier from server response
            if (response.startsWith("You have been assigned ID: ")) {
                I = response.substring("You have been assigned ID: ".length());
            }
            
            // Initialize message receiver thread
            Thread rT = new Thread(new receiver());
            rT.setDaemon(true);
            rT.start();
            
            // Process user input until exit
            handle(input);
            
        } catch (IOException exception) {
            // Display error message if connection fails
            System.out.println("Error: " + exception.getMessage());
        }
    }
    
 
    private void handle(Scanner input) throws IOException {
        while (1!=0) {
            // Read user's message or command
            String message = input.nextLine();
            
            // Process commands
            if (message.equals("#exit")) {
                // Send exit notification to server
                out.print("#exit");
                out.println();
                break;
            } else if (message.equals("#save")) {
                // Handle save log command
                System.out.print("Saving chat log to: " + CONVERSATION_LOG);
                System.out.println();
                System.out.print("Chat log saved successfully.");
                System.out.println();
                continue;
            }
            
            // Send regular message to server
            out.print(message);
            out.println();
            
            // Log message if it's not a special command
            if (!message.startsWith("[print-receiver]:") && !message.startsWith("#search ")) {
                record(user, I, message);
            }
        }
        
        // Cleanup resources
        connection.close();
        System.exit(0);
    }
    
  
    private void record(String username, String id, String content) {
        try (FileWriter fileOutput = new FileWriter(CONVERSATION_LOG, true);
             BufferedWriter bufferedOutput = new BufferedWriter(fileOutput);
             PrintWriter logOutput = new PrintWriter(bufferedOutput)) {
            
            // Format timestamp
            SimpleDateFormat date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            String time = date.format(new Date());
            
            // Write formatted message to log
            logOutput.print("[" +time + "] " + username + " (" + id + "): " + content);
            logOutput.println();
            
        } catch (IOException exception) {
            // Handle logging errors
            System.out.println("Error saving message to local log: " + exception.getMessage());
        }
    }
    
    //Thread for receiving and processing incoming messages
    private class receiver implements Runnable {
        @Override
        public void run() {
            try {
                String received;
                // Keep reading messages from server until connection closes
                while ((received = in.readLine()) != null) {
                    // Display the message
                    System.out.print(received);
                    System.out.println();
                    
                    // Skip logging system messages
                    boolean sys = 
                        received.equals("Enter your username:") || 
                        received.startsWith("You have been assigned ID:") ||
                        received.startsWith("=== Search Results ===") ||
                        received.equals("=== End of Results ===") ||
                        received.startsWith("Receivers of your message") ||
                        received.equals("No results found.") ||
                        received.startsWith("=== Chat History ===") ||
                        received.equals("=== End of History ===");
                    
                    // Log non-system messages
                    if (!sys) {
                        try (FileWriter fileOutput = new FileWriter(CONVERSATION_LOG, true);
                             BufferedWriter bufferedOutput = new BufferedWriter(fileOutput);
                             PrintWriter logOutput = new PrintWriter(bufferedOutput)) {
                            
                            logOutput.println(received);
                            
                        } catch (IOException exception) {
                            System.out.print("Error logging received message: " + exception.getMessage());
                            System.out.println();
                        }
                    }
                }
            } catch (IOException exception) {
                System.out.print("Connection to server lost.");
                System.out.println();
            }
        }
    }
    
    //Application entry point//
    public static void main(String[] args) {
        // Default connection parameters
        String host = "localhost";
        int port = 6666;
        
        // Override defaults with command line arguments if provided
        if (args.length > 0) {
            host = args[0];
        }
        
        if (args.length > 1) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                System.out.print("Invalid port number. Using default port 6666."); 
                System.out.println();
            }
        }
        // Create and start the application
        try {
            ChatClient application = new ChatClient(host, port);
            application.launch();
        } catch (IOException exception) {
            System.out.print("Error connecting to server: " + exception.getMessage()); 
            System.out.println();
        }
    }
}