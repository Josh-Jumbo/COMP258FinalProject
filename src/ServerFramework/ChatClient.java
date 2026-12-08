package ServerFramework;

import java.io.*;
import java.util.ArrayList;

// Used to read a whole file into a byte array.
import java.nio.file.Files;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */
public class ChatClient extends AbstractClient {
    //Instance variables **********************************************

    /**
     * The interface type variable. It allows the implementation of the display
     * method in the client.
     */
    ChatIF clientUI;
    private String userName;

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    //Constructors ****************************************************
    /**
     * Constructs an instance of the chat client.
     *
     * @param host The server to connect to.
     * @param port The port number to connect on.
     * @param clientUI The interface type variable.
     */
    public ChatClient(String host, int port, ChatIF clientUI)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        openConnection();
    }

    public ChatClient(String host, int port, ChatIF clientUI, String userName)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        setUserName(userName);
        openConnection();

        System.out.println("User Name: " + userName);

        // Tell the server who we are as soon as we connect.
        Envelope env = new Envelope("login", userName, "");
        sendToServer(env);

    }

    //Instance methods ************************************************
    /**
     * This method handles all data that comes in from the server.
     *
     * @param msg The message from the server.
     */
    public void handleMessageFromServer(Object msg) {

        // Envelopes carry commands; anything else is plain chat text.
        if (msg instanceof Envelope) {
            handleEvelopeFromServer(msg);
        } else {
            clientUI.display(msg.toString());
        }
    }

    public void handleEvelopeFromServer(Object msg) {
        Envelope env = (Envelope) msg;

        // Display the connected users returned by the server.
        if (env.getCommand().equals("who")) {

            ArrayList<String> users
                    = (ArrayList<String>) env.getArg2();

            System.out.println("count:" + users.size());

            for (int i = 0; i < users.size(); i++) {
                clientUI.display(users.get(i));
            }

        } else if (env.getCommand().equals("#ftplist")) {

            // Retrieve the filenames from the response envelope.
            String[] filenames = (String[]) env.getArg2();

            // Pass the filenames to the client interface.
            clientUI.showServerFiles(filenames);

            // Show how many files the server returned.
            clientUI.display(
                    "File list received: "
                    + filenames.length + " file(s).");

        // The server answered #ftpget with the file's bytes in arg2.
        } else if (env.getCommand().equals("#ftpget")) {

            saveDownloadedFile(env);
        }
    }

    /**
     * This method handles all data coming from the UI
     *
     * @param message The message from the UI.
     */
    public void handleMessageFromClientUI(String message) {

        // Messages starting with # are commands; everything else is chat.
        if (message.charAt(0) == '#') {

            handleClientCommand(message);

        } else {
            try {
                sendToServer(message);
            } catch (IOException e) {
                clientUI.display("Could not send message to server.  Terminating client.......");
                quit();
            }
        }
    }

    /**
     * Converts a local file to a byte[] and sends it to the server. Envelope:
     * command = #ftpUpload, arg1 = filename, arg2 = file bytes.
     *
     * @param file The local file chosen by the user.
     * @throws IOException if the file cannot be read or sent.
     */
    public void uploadFile(File file) throws IOException {

        // Read the entire file into memory as a byte array.
        byte[] contents = Files.readAllBytes(file.toPath());

        // Build the Envelope: command, filename, file contents.
        Envelope env = new Envelope("#ftpUpload", file.getName(), contents);

        // Send the Envelope to the server.
        sendToServer(env);
    }

    // Ask the server for the names of the uploaded files.
    public void requestFileList() {

        if (isConnected()) {
            try {
                // No filename or file contents are needed for this request.
                Envelope request = new Envelope("#ftplist", "", null);

                // Send the request through the existing connection.
                sendToServer(request);

            } catch (IOException ex) {
                clientUI.display(
                        "Could not request the file list: "
                        + ex.getMessage());
            }

        } else {
            clientUI.display("Connect to the server first.");
        }
    }

    /**
     * Asks the server to send one of its stored files.
     * Envelope: command = #ftpget, arg1 = filename.
     *
     * @param fileName The name of the file chosen from the list.
     */
    public void requestFile(String fileName) {

        if (isConnected()) {
            try {
                // Only the name is needed; the server finds the file itself.
                Envelope request = new Envelope("#ftpget", fileName);

                // Send the request through the existing connection.
                sendToServer(request);

            } catch (IOException ex) {
                clientUI.display(
                        "Could not request the file: "
                        + ex.getMessage());
            }

        } else {
            clientUI.display("Connect to the server first.");
        }
    }

    /**
     * Saves a file received from the server into the local downloads folder.
     *
     * @param env The Envelope holding the filename (arg1) and bytes (arg2).
     */
    private void saveDownloadedFile(Envelope env) {
        try {
            // Keep only the file name so "../" cannot escape the folder.
            String fileName = new File(env.getArg1()).getName();

            // Get the file contents back out of the Envelope.
            byte[] contents = (byte[]) env.getArg2();

            // Create the downloads folder if it does not exist yet.
            File downloadsDir = new File("downloads");
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs();
            }

            // Write the bytes to downloads/<filename>.
            File saved = new File(downloadsDir, fileName);
            Files.write(saved.toPath(), contents);

            // Tell the user where the file was saved.
            clientUI.display("Downloaded " + fileName
                    + " to " + saved.getAbsolutePath());

        } catch (IOException | ClassCastException e) {
            // The file could not be saved, or arg2 was not a byte array.
            clientUI.display("Download failed: " + e.getMessage());
        }
    }

    /**
     * This method terminates the client.
     */
    public void quit() {
        try {
            closeConnection();
        } catch (IOException e) {
        }
        System.exit(0);
    }

    public void connectionClosed() {

        System.out.println("Connection closed");

    }

    public void handleClientCommand(String message) {
// Request filenames when the user types #ftplist.
        if (message.equals("#ftplist")) {
            requestFileList();

        // Request a file when the user types #ftpget filename.
        } else if (message.indexOf("#ftpget") == 0) {

            String fileName = message.substring(7).trim();
            if (fileName.isEmpty()) {
                clientUI.display("Usage: #ftpget filename");
            } else {
                requestFile(fileName);
            }

        } else if (message.equals("#quit")) {
            clientUI.display("Disconnecting from server");
            try {
                closeConnection();
            } catch (IOException e) {
            };

        } else if (message.indexOf("#setHost") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change host while connected");
            } else {
                setHost(message.substring(8, message.length()));
            }

        } else if (message.indexOf("#setPort") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change port while connected");
            } else {
                setPort(Integer.parseInt(message.substring(8, message.length())));
            }

        } else if (message.equals("#login")) {

            if (isConnected()) {
                clientUI.display("already connected");
            } else {

                try {

                    openConnection();
                } catch (IOException e) {
                    clientUI.display("failed to connect to server.");
                }
            }
        } else {
            Envelope env = null;

            if (message.indexOf("#join") == 0) {
                String command = "join";
                String arg
                        = message.substring(message.indexOf(" "), message.length());
                arg = arg.trim();
                env = new Envelope(command, arg, "");
            } else if (message.indexOf("#pm") == 0) {
                String command = "pm";
                String args[] = message.split(" ");
                String arg1 = args[1];

                env = new Envelope();
                env.setCommand(command);
                env.setArg1(arg1);

                String arg2 = message.substring(message.indexOf(arg1) + arg1.length(), message.length());
                env.setArg2(arg2);
            } else if (message.indexOf("#yell") == 0) {
                String command = "yell";
                String arg1 = message.substring(message.indexOf(" "), message.length());
                arg1 = arg1.trim();
                env = new Envelope(command, arg1);
            } else if (message.indexOf("#who") == 0) {
                env = new Envelope();
                env.setCommand("who");
            }

            try {
                sendToServer(env);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    //Hook method implementations
    //These hooks are implemented from empty methods in the parent class
    @Override
    protected void connectionException(Exception exception) {
        System.out.println("The connection to the server has been lost. Please try again");
    }

}