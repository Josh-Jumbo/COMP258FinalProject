package ServerFramework;

import java.util.ArrayList;
import java.io.File;

// Thrown when a file cannot be written.
import java.io.IOException;
// Used to write a byte array to a file.
import java.nio.file.Files;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

        try {
            this.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    //Instance methods ************************************************
    /**
     * This method handles any messages received from the client.
     *
     * @param msg The message received from the client.
     * @param client The connection from which the message originated.
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        // Envelopes carry commands; anything else is plain chat text.
        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);
        } else {
            this.sendToAllClientsInRoom(msg, client);
        }
    }

    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {

        if (env.getCommand().equals("login")) {

            String userName = env.getArg1();
            userName = userName.trim();
            client.setInfo("userName", userName);
            client.setInfo("room", "lobby");
            this.sendToAllClients(userName + " has just joined.");
        } else if (env.getCommand().equals("join")) {
            client.setInfo("room", env.getArg1());
            this.sendDirectlyToClient("You are now in " + env.getArg1(), client);

        } else if (env.getCommand().equals("pm")) {
            String user = env.getArg1();
            String msg = env.getArg2().toString();

            msg = "From: " + client.getInfo("userName") + ":+" + msg;
            this.sendToAClient(msg, user);
        } else if (env.getCommand().equals("yell")) {
            this.sendToAllClients(client.getInfo("userName") + " yelled:" + env.getArg1());
        } else if (env.getCommand().equals("who")) {
            ArrayList<String> users = getUsers();
            env.setArg2(users);
            this.sendDirectlyToClient(env, client);

            // Save an uploaded file.
        } else if (env.getCommand().equals("#ftpUpload")) {
            handleFtpUpload(env, client);

            // Return the names of the files stored on the server.
        } else if (env.getCommand().equals("#ftplist")) {
            handleFtpList(client);

            // Send one stored file to the client that asked for it.
        } else if (env.getCommand().equals("#ftpget")) {
            handleFtpGet(env, client);
        }
    }

    /**
     * Rebuilds an uploaded file from the Envelope and stores it in uploads/.
     *
     * @param env The Envelope holding the filename (arg1) and bytes (arg2).
     * @param client The connection that sent the file.
     */
    private void handleFtpUpload(Envelope env, ConnectionToClient client) {
        try {
            // Keep only the file name so "../" cannot escape the uploads folder.
            String fileName = new File(env.getArg1()).getName();

            // Get the file contents back out of the Envelope.
            byte[] contents = (byte[]) env.getArg2();

            // Create the uploads folder if it does not exist yet.
            File uploadsDir = new File("uploads");
            if (!uploadsDir.exists()) {
                uploadsDir.mkdirs();
            }

            // Write the bytes to uploads/<filename>.
            Files.write(new File(uploadsDir, fileName).toPath(), contents);

            // Log the upload on the server console.
            System.out.println("Saved upload: " + fileName
                    + " (" + contents.length + " bytes)");

            // Confirm to the client that the file arrived.
            this.sendDirectlyToClient("Server received " + fileName, client);
        } catch (IOException | ClassCastException e) {
            // The file could not be saved, or arg2 was not a byte array.
            e.printStackTrace();
            this.sendDirectlyToClient("Upload failed on server.", client);
        }
    }

    // Send the available filenames to the requesting client.
    private void handleFtpList(ConnectionToClient client) {

        try {
            // Use the same folder as the upload method.
            File uploadsDir = new File("uploads");

            // Create the folder if no files have been uploaded yet.
            Files.createDirectories(uploadsDir.toPath());

            // Read the entries in the uploads folder.
            File[] entries = uploadsDir.listFiles();

            if (entries == null) {
                sendDirectlyToClient(
                        "Could not read the uploads folder.",
                        client);

            } else {
                ArrayList<String> filenames = new ArrayList<>();

                // Include files only, excluding subfolders.
                for (int i = 0; i < entries.length; i++) {
                    if (entries[i].isFile()) {
                        filenames.add(entries[i].getName());
                    }
                }

                // Arrange filenames alphabetically.
                java.util.Collections.sort(filenames);

                // Convert the names into an array for the response.
                String[] fileArray = filenames.toArray(new String[0]);

                // Put the filenames in arg2 of the envelope.
                Envelope response = new Envelope(
                        "#ftplist",
                        "",
                        fileArray);

                // Reply only to the client that requested the list.
                sendDirectlyToClient(response, client);
            }

        } catch (IOException ex) {
            sendDirectlyToClient(
                    "Could not list files: " + ex.getMessage(),
                    client);
        }
    }

    /**
     * Sends the requested file from uploads/ back to the client.
     *
     * @param env The Envelope holding the requested filename (arg1).
     * @param client The connection that asked for the file.
     */
    private void handleFtpGet(Envelope env, ConnectionToClient client) {
        try {
            // Keep only the file name so "../" cannot escape the uploads folder.
            String fileName = new File(env.getArg1()).getName();
            File file = new File("uploads", fileName);

            // Tell the client if the file does not exist.
            if (!file.isFile()) {
                sendDirectlyToClient(
                        "File not found on server: " + fileName,
                        client);
                return;
            }

            // Read the file into a byte array.
            byte[] contents = Files.readAllBytes(file.toPath());

            // Reply with the same command, the filename and the bytes.
            sendDirectlyToClient(
                    new Envelope("#ftpget", fileName, contents),
                    client);

            // Log the download on the server console.
            System.out.println("Sent download: " + fileName
                    + " (" + contents.length + " bytes)");

        } catch (IOException ex) {
            // The file exists but could not be read.
            sendDirectlyToClient(
                    "Download failed on server: " + ex.getMessage(),
                    client);
        }
    }

    // Send a message or Envelope to one specific client connection.
    public void sendDirectlyToClient(Object message, ConnectionToClient client) {
        try {
            client.sendToClient(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Build a list of the user names of all connected clients.
    public ArrayList<String> getUsers() {

        ArrayList<String> users = new ArrayList<>();
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {

            ConnectionToClient c2c = (ConnectionToClient) clientThreadList[i];
            String user = c2c.getInfo("userName").toString();
            users.add(user);

        }
        return users;
    }

    // Send a message to the client with the given user name.
    public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String thisUser = target.getInfo("userName").toString();
                if (thisUser.equals(user)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    // Send a message to every client in the same room as the sender.
    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        String room = client.getInfo("room").toString();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = target.getInfo("room").toString();
                if (targetRoom.equals(room)) {
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * starts listening for connections.
     */
    @Override
    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * stops listening for connections.
     */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    //Class methods ***************************************************
    /**
     * This method is responsible for the creation of the server instance (there
     * is no UI in this phase).
     *
     * @param args[0] The port number to listen on. Defaults to 5555 if no
     * argument is entered.
     */
    public static void main(String[] args) {
        int port = 0; //Port to listen on

        port = DEFAULT_PORT; //Set port to 5555

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    protected void clientDisconnected(ConnectionToClient client) {

        System.out.println("<Client disconected:" + client + ">");

    }

    synchronized protected void clientException(
            ConnectionToClient client, Throwable exception) {

        System.out.println("<Client disconected:" + client + " was removed from session>");
    }

}