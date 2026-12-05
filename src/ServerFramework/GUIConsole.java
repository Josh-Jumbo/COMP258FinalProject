package ServerFramework;

import javax.swing.*;
import java.awt.event.*;
import java.awt.*;
import java.io.IOException;
import java.io.File;

public class GUIConsole extends JFrame implements ChatIF {

    // The connection to the server (created when the user clicks Open).
    ChatClient client;

    // Chat and connection controls.
    private JButton closeB = new JButton("Close");
    private JButton openB = new JButton("Open");
    private JButton sendB = new JButton("Send");
    private JButton quitB = new JButton("Quit");
    private JTextField portTxF = new JTextField("5555");
    private JTextField hostTxF = new JTextField("127.0.0.1");
    private JTextField userTxF = new JTextField("        ");
    private JTextField messageTxF = new JTextField("");
    private JLabel portLB = new JLabel("Port: ", JLabel.RIGHT);
    private JLabel hostLB = new JLabel("Host: ", JLabel.RIGHT);
    private JLabel userLB = new JLabel("User Name: ", JLabel.RIGHT);
    private JLabel messageLB = new JLabel("Message: ", JLabel.RIGHT);
    private JTextArea messageList = new JTextArea();

    // Remember the local file selected by the user.
    // The file is not uploaded until the user clicks Upload.
    private File selectedFile;

    // Open the file-selection window.
    private JButton browseB = new JButton("Browse");

    // Send the selected file to the server.
    private JButton uploadB = new JButton("Upload");

    // Display the selected filename.
    private JLabel selectedFileLB = new JLabel("No file selected");

    public GUIConsole(String host, int port) {

        super("Simple Chat GUI");

        setSize(300, 400);
        setLayout(new BorderLayout(5, 5));

        // Panel holding the connection and chat controls.
        JPanel bottom = new JPanel();

        add("Center", messageList);
        add("South", bottom);

        bottom.setLayout(new GridLayout(6, 2, 5, 5));
        bottom.add(hostLB);
        bottom.add(hostTxF);
        bottom.add(portLB);
        bottom.add(portTxF);

        bottom.add(userLB);
        bottom.add(userTxF);

        bottom.add(messageLB);
        bottom.add(messageTxF);
        bottom.add(openB);
        bottom.add(sendB);
        bottom.add(closeB);
        bottom.add(quitB);

        // Create a panel for the file-selection controls.
        JPanel fileSelectionPanel = new JPanel(new BorderLayout(5, 5));

        // Place the Browse button on the left.
        fileSelectionPanel.add(browseB, BorderLayout.WEST);

        // Display the filename beside the Browse button.
        fileSelectionPanel.add(selectedFileLB, BorderLayout.CENTER);

        // Place the Upload button on the right, beside the filename.
        fileSelectionPanel.add(uploadB, BorderLayout.EAST);

        // Place the file-selection panel above the chat area.
        add(fileSelectionPanel, BorderLayout.NORTH);
        setVisible(true);

        // All event handlers here

        // Run this code whenever the user clicks Send.
        sendB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                send(messageTxF.getText());
            }
        });

        // Run this code whenever the user clicks Open.
        openB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (client != null && client.isConnected()) {
                    display("You are already connected\n");
                } else {
                    String host = hostTxF.getText();
                    int port = Integer.parseInt(portTxF.getText());
                    String userName = userTxF.getText();
                    System.out.println("User Name as of OpenB:" + userName);

                    connectToServer(host, port, userName);
                }
            }
        });

        // Run this code whenever the user clicks Browse.
        browseB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                // Create a window for choosing a local file.
                JFileChooser chooser = new JFileChooser();

                // Allow the user to select files only.
                chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);

                // Open the chooser above the client window.
                int result = chooser.showOpenDialog(GUIConsole.this);

                // Continue only if the user selected a file and clicked Open.
                if (result == JFileChooser.APPROVE_OPTION) {

                    // Remember the selected file for later uploading.
                    selectedFile = chooser.getSelectedFile();

                    // Show the filename in the client window.
                    selectedFileLB.setText(selectedFile.getName());

                    // Show the full path when hovering over the filename.
                    selectedFileLB.setToolTipText(
                            selectedFile.getAbsolutePath());
                }
            }
        });

        // Run this code whenever the user clicks Upload.
        uploadB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                // Stop if the client is not connected to the server.
                if (client == null || !client.isConnected()) {
                    display("Connect to the server before uploading.");

                // Stop if the user has not chosen a file with Browse.
                } else if (selectedFile == null) {
                    display("Browse for a file first.");

                } else {
                    try {
                        // Convert the file to bytes and send it to the server.
                        client.uploadFile(selectedFile);

                        // Tell the user the upload was sent.
                        display("Uploaded: " + selectedFile.getName());
                    } catch (IOException ex) {
                        // The file could not be read or sent.
                        display("Upload failed: " + ex.getMessage());
                    }
                }
            }
        });

    }

    // Pass a chat message or #command to the client.
    public void send(String message) {
        client.handleMessageFromClientUI(message);
    }

    // Show a message at the top of the chat area.
    public void display(String message) {
        messageList.insert(message + "\n", 0);
    }

    // Create the client and connect to the server.
    public void connectToServer(String host, int port, String userName) {
        try {
            System.out.println("User Name as of C2Server:" + userName);
            client = new ChatClient(host, port, this, userName);
        } catch (IOException exception) {
            System.out.println("Error: Can't setup connection!!!!"
                    + " Terminating client.");
            System.exit(1);
        }
    }

    // Test driver
    public static void main(String[] args) {
        GUIConsole gui = new GUIConsole("127.0.0.1", 5555);
    }

}