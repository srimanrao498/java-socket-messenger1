import java.io.*;
import java.net.*;

public class MessengerClient {
    public static void main(String[] args) {
        String serverIP = "127.0.0.1"; // change if needed
        int serverPort = 5000;

        try (
                Socket socket = new Socket(serverIP, serverPort);
                BufferedReader serverIn = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter serverOut = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader userInput = new BufferedReader(new InputStreamReader(System.in))
        ) {
            System.out.println("Connected to server at " + serverIP + ":" + serverPort);

            // Read initial server message
            String serverMessage = serverIn.readLine();
            System.out.println(serverMessage);

            // Send client name
            String name = userInput.readLine();
            serverOut.println(name);

            // Thread to receive messages from server
            Thread receiveThread = new Thread(() -> {
                try {
                    String msg;
                    while ((msg = serverIn.readLine()) != null) {
                        System.out.println(msg);
                    }
                } catch (IOException e) {
                    System.out.println("Disconnected from server.");
                }
            });
            receiveThread.start();

            // Main loop for sending commands
            while (true) {
                System.out.println("\nChoose an option:");
                System.out.println("1. LIST - Request client list");
                System.out.println("2. MSG - Send private message");
                System.out.println("3. BROADCAST - Send message to all");
                System.out.println("4. EXIT - Exit program");
                System.out.print("Enter choice: ");

                String choice = userInput.readLine();

                if (choice.equals("1")) {
                    serverOut.println("LIST");

                } else if (choice.equals("2")) {
                    System.out.print("Enter receiver name: ");
                    String receiver = userInput.readLine();
                    System.out.print("Enter message: ");
                    String message = userInput.readLine();
                    serverOut.println("MSG:" + receiver + ":" + message);

                } else if (choice.equals("3")) {
                    System.out.print("Enter broadcast message: ");
                    String message = userInput.readLine();
                    serverOut.println("BROADCAST:" + message);

                } else if (choice.equals("4")) {
                    serverOut.println("EXIT");
                    System.out.println("Exiting...");
                    break;

                } else {
                    System.out.println("Invalid choice.");
                }
            }

        } catch (IOException e) {
            System.out.println("Client error: " + e.getMessage());
        }
    }
}