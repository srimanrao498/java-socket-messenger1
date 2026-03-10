import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public class MessengerServer {
    private static final int PORT = 5000;

    // Stores clientName -> ClientHandler
    private static final ConcurrentHashMap<String, ClientHandler> clients = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        System.out.println("Server is starting on port " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server started. IP: " +
                    InetAddress.getLocalHost().getHostAddress() + ", PORT: " + PORT);

            while (true) {
                Socket socket = serverSocket.accept();
                ClientHandler clientHandler = new ClientHandler(socket);
                clientHandler.start();
            }
        } catch (IOException e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }

    // Send updated client list to all connected clients
    public static void broadcastClientList() {
        StringBuilder sb = new StringBuilder("CLIENT_LIST ");
        for (String name : clients.keySet()) {
            sb.append(name).append(",");
        }
        String clientListMessage = sb.toString();

        for (ClientHandler client : clients.values()) {
            client.sendMessage(clientListMessage);
        }
    }

    // Broadcast normal message to all
    public static void broadcastMessage(String sender, String message) {
        String fullMessage = "[Broadcast from " + sender + "]: " + message;
        for (ClientHandler client : clients.values()) {
            client.sendMessage(fullMessage);
        }
    }

    // Send private message
    public static void sendPrivateMessage(String sender, String receiver, String message) {
        ClientHandler target = clients.get(receiver);
        if (target != null) {
            target.sendMessage("[Private from " + sender + "]: " + message);
        } else {
            ClientHandler senderClient = clients.get(sender);
            if (senderClient != null) {
                senderClient.sendMessage("Server: Client '" + receiver + "' not found.");
            }
        }
    }

    // Force disconnect a client
    public static void forceCloseClient(String clientName) {
        ClientHandler target = clients.get(clientName);
        if (target != null) {
            target.sendMessage("Server: You have been disconnected by server.");
            target.closeConnection();
        }
    }

    static class ClientHandler extends Thread {
        private Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String clientName;
        private String clientIP;

        public ClientHandler(Socket socket) {
            this.socket = socket;
            this.clientIP = socket.getInetAddress().getHostAddress();
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                out.println("Enter your name:");
                clientName = in.readLine();

                if (clientName == null || clientName.trim().isEmpty()) {
                    out.println("Invalid name. Connection closed.");
                    closeConnection();
                    return;
                }

                // Check duplicate name
                synchronized (clients) {
                    if (clients.containsKey(clientName)) {
                        out.println("Name already exists. Connection closed.");
                        closeConnection();
                        return;
                    }
                    clients.put(clientName, this);
                }

                System.out.println("Client connected: " + clientName +
                        " | IP: " + clientIP +
                        " | Thread: " + this.getName());

                out.println("Connected to server successfully.");
                out.println("Your IP: " + clientIP + ", Thread: " + this.getName());

                broadcastClientList();
                broadcastMessage("Server", clientName + " joined the chat.");

                String message;
                while ((message = in.readLine()) != null) {
                    if (message.equalsIgnoreCase("LIST")) {
                        sendClientDirectory();
                    } else if (message.startsWith("MSG:")) {
                        // Format: MSG:receiver:message
                        String[] parts = message.split(":", 3);
                        if (parts.length == 3) {
                            sendPrivateMessage(clientName, parts[1], parts[2]);
                        } else {
                            out.println("Invalid private message format. Use: MSG:clientName:message");
                        }
                    } else if (message.startsWith("BROADCAST:")) {
                        // Format: BROADCAST:message
                        String[] parts = message.split(":", 2);
                        if (parts.length == 2) {
                            broadcastMessage(clientName, parts[1]);
                        } else {
                            out.println("Invalid broadcast format. Use: BROADCAST:message");
                        }
                    } else if (message.startsWith("CLOSE:")) {
                        // Format: CLOSE:clientName
                        String[] parts = message.split(":", 2);
                        if (parts.length == 2) {
                            forceCloseClient(parts[1]);
                        }
                    } else if (message.equalsIgnoreCase("EXIT")) {
                        break;
                    } else {
                        out.println("Unknown command.");
                    }
                }

            } catch (IOException e) {
                System.out.println("Connection error with client " + clientName + ": " + e.getMessage());
            } finally {
                removeClient();
                closeConnection();
            }
        }

        public void sendClientDirectory() {
            StringBuilder sb = new StringBuilder("Client Directory:\n");
            for (ClientHandler client : clients.values()) {
                sb.append("Name: ").append(client.clientName)
                  .append(", IP: ").append(client.clientIP)
                  .append(", Thread: ").append(client.getName())
                  .append("\n");
            }
            out.println(sb.toString());
        }

        public void sendMessage(String message) {
            out.println(message);
        }

        public void removeClient() {
            if (clientName != null && clients.containsKey(clientName)) {
                clients.remove(clientName);
                System.out.println("Client disconnected: " + clientName);
                broadcastClientList();
                broadcastMessage("Server", clientName + " left the chat.");
            }
        }

        public void closeConnection() {
            try {
                if (socket != null && !socket.isClosed()) socket.close();
            } catch (IOException e) {
                System.out.println("Error closing socket: " + e.getMessage());
            }
        }
    }
}