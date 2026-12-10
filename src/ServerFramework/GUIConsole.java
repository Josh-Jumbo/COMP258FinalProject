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
    private JTextField userTxF = new JTextField("");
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

    // Ask the server for its current list of files.
    private JButton refreshFilesB = new JButton("Refresh Files");

    // Ask the server to send the file chosen in the list.
    private JButton downloadB = new JButton("Download");

    // Store the filenames displayed in the list.
    private DefaultListModel<String> serverFileModel =
            new DefaultListModel<>();

    // Display the filenames and allow one file to be selected.
    private JList<String> serverFileList =
            new JList<>(serverFileModel);

    // Test driver
    public static void main(String[] args) {

        // Create the window on Swing's event thread.
        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {
                new GUIConsole("127.0.0.1", 5555);
            }
        });
    }

    public GUIConsole(String host, int port) {
        super("Chat and File Transfer");

        setSize(1000, 650);
        setMinimumSize(new Dimension(950, 550));
        setLayout(new BorderLayout(12, 12));

        // Use our shutdown method when the window's X is clicked.
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));

        Color blue = new Color(35, 85, 145);
        Color green = new Color(35, 115, 85);
        Color grey = new Color(85, 95, 110);

        // Add padding and a light background around the main sections.
        JPanel content = (JPanel) getContentPane();
        content.setBackground(new Color(245, 247, 250));
        content.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Panel holding the connection and chat controls.
        // Connection settings are at the top; chat entry is at the bottom.
        JPanel connectionPanel =
                new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));

        connectionPanel.setBorder(
                BorderFactory.createTitledBorder("Connection"));

        hostTxF.setColumns(10);
        portTxF.setColumns(5);
        userTxF.setColumns(10);

        connectionPanel.add(hostLB);
        connectionPanel.add(hostTxF);
        connectionPanel.add(portLB);
        connectionPanel.add(portTxF);
        connectionPanel.add(userLB);
        connectionPanel.add(userTxF);
        connectionPanel.add(openB);
        connectionPanel.add(closeB);
        connectionPanel.add(quitB);

        add(connectionPanel, BorderLayout.NORTH);

        // Create a panel for the file-selection controls.
        JPanel fileSelectionPanel =
                new JPanel(new BorderLayout(8, 8));

        fileSelectionPanel.setBorder(
                BorderFactory.createTitledBorder("Local File Selection"));

        // Place the Browse button on the left.
        fileSelectionPanel.add(browseB, BorderLayout.WEST);

        // Display the filename beside the Browse button.
        selectedFileLB.setBorder(
                BorderFactory.createEmptyBorder(5, 8, 5, 8));

        fileSelectionPanel.add(selectedFileLB, BorderLayout.CENTER);

        // Place the Upload button on the right, beside the filename.
        fileSelectionPanel.add(uploadB, BorderLayout.EAST);

        // Display chat and status messages in a scrollable area.
        messageList.setEditable(false);
        messageList.setLineWrap(true);
        messageList.setWrapStyleWord(true);
        messageList.setFont(
                new Font("SansSerif", Font.PLAIN, 14));
        messageList.setMargin(new Insets(10, 10, 10, 10));

        JPanel chatPanel = new JPanel(new BorderLayout());

        chatPanel.setBorder(
                BorderFactory.createTitledBorder(
                        "Chat and Transfer Messages"));

        chatPanel.add(
                new JScrollPane(messageList),
                BorderLayout.CENTER);

        chatPanel.setMinimumSize(new Dimension(250, 150));

        // Create a panel for the server's available files.
        JPanel serverFilesPanel =
                new JPanel(new BorderLayout(8, 8));

        // Add a heading around the panel.
        serverFilesPanel.setBorder(
                BorderFactory.createTitledBorder("Server Files"));

        // Reserve space on the right side of the window.
        serverFilesPanel.setPreferredSize(new Dimension(300, 300));
        serverFilesPanel.setMinimumSize(new Dimension(250, 150));

        // Allow the user to select one filename at a time.
        serverFileList.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        serverFileList.setFont(
                new Font("SansSerif", Font.PLAIN, 14));
        serverFileList.setFixedCellHeight(28);
        serverFileList.setSelectionBackground(blue);
        serverFileList.setSelectionForeground(Color.WHITE);

        // Add scrolling when there are many filenames.
        serverFilesPanel.add(
                new JScrollPane(serverFileList),
                BorderLayout.CENTER);

        // Stack the Refresh and Download buttons below the list.
        JPanel fileButtonsPanel =
                new JPanel(new GridLayout(2, 1, 5, 5));

        fileButtonsPanel.add(refreshFilesB);
        fileButtonsPanel.add(downloadB);

        serverFilesPanel.add(
                fileButtonsPanel,
                BorderLayout.SOUTH);

        // Display the panel beside the chat area.
        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                chatPanel,
                serverFilesPanel);

        split.setResizeWeight(0.60);
        split.setDividerLocation(550);
        split.setBorder(null);

        JPanel middle = new JPanel(new BorderLayout(8, 8));

        // Place the file-selection panel above the chat area.
        middle.add(fileSelectionPanel, BorderLayout.NORTH);
        middle.add(split, BorderLayout.CENTER);

        add(middle, BorderLayout.CENTER);

        // Place message entry and Send together below the main sections.
        JPanel bottom = new JPanel(new BorderLayout(8, 0));

        messageTxF.setFont(
                new Font("SansSerif", Font.PLAIN, 14));

        bottom.add(messageLB, BorderLayout.WEST);
        bottom.add(messageTxF, BorderLayout.CENTER);
        bottom.add(sendB, BorderLayout.EAST);

        add(bottom, BorderLayout.SOUTH);

        // Give the buttons consistent colors and spacing.
        styleButton(openB, blue);
        styleButton(sendB, blue);
        styleButton(browseB, green);
        styleButton(uploadB, green);
        styleButton(refreshFilesB, green);
        styleButton(downloadB, green);
        styleButton(closeB, grey);
        styleButton(quitB, grey);

        // Explain each button when the user hovers over it.
        openB.setToolTipText("Connect to the server.");
        closeB.setToolTipText("Disconnect from the server.");
        quitB.setToolTipText("Close the application.");
        browseB.setToolTipText("Choose a local file to upload.");
        uploadB.setToolTipText("Upload the selected local file.");
        refreshFilesB.setToolTipText("Refresh the server file list.");
        downloadB.setToolTipText("Download the selected server file.");
        sendB.setToolTipText("Send a chat message or command.");

        // All event handlers here
        // Run this code whenever the user clicks Send.
        sendB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                send(messageTxF.getText());
            }
        });

        // Pressing Enter also sends the message.
        messageTxF.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                send(messageTxF.getText());
            }
        });

        // Run this code whenever the user clicks Open.
        openB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                if (client != null && client.isConnected()) {
                    display("You are already connected\n");

                } else {
                    String host = hostTxF.getText().trim();
                    String userName = userTxF.getText().trim();

                    if (host.isEmpty()) {
                        display("Enter a host.");

                    } else if (userName.isEmpty()) {
                        display("Enter a username.");

                    } else {
                        try {
                            int port = Integer.parseInt(
                                    portTxF.getText().trim());

                            if (port < 1 || port > 65535) {
                                display(
                                        "Enter a port between 1 and 65535.");
                            } else {
                                System.out.println(
                                        "User Name as of OpenB:"
                                        + userName);

                                connectToServer(host, port, userName);
                            }

                        } catch (NumberFormatException ex) {
                            display("The port must be a whole number.");
                        }
                    }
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
                chooser.setFileSelectionMode(
                        JFileChooser.FILES_ONLY);

                // Open the chooser above the client window.
                int result =
                        chooser.showOpenDialog(GUIConsole.this);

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
                if (client == null || client.isConnected() == false) {
                    display("Connect to the server before uploading.");

                    // Stop if the user has not chosen a file with Browse.
                } else if (selectedFile == null) {
                    display("Browse for a file first.");

                } else {
                    try {
                        // Convert the file to bytes and send it to the server.
                        client.uploadFile(selectedFile);

                        // Tell the user the upload was sent.
                        display(
                                "Upload sent: "
                                + selectedFile.getName());

                    } catch (IOException ex) {
                        // The file could not be read or sent.
                        display(
                                "Upload failed: "
                                + ex.getMessage());
                    }
                }
            }
        });

        // Request a fresh file list when the button is clicked.
        refreshFilesB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                if (client == null || client.isConnected() == false) {
                    display("Connect to the server first.");
                } else {
                    client.requestFileList();
                }
            }
        });

        // Request the highlighted file when Download is clicked.
        downloadB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {

                // Find out which file the user picked in the list.
                String chosen = serverFileList.getSelectedValue();

                if (client == null || client.isConnected() == false) {
                    display("Connect to the server first.");

                    // Stop if nothing is selected in the list.
                } else if (chosen == null) {
                    display("Choose a file from the list first.");

                } else {
                    // Ask the server for the chosen file.
                    client.requestFile(chosen);
                }
            }
        });

        // Disconnect while keeping the client window open.
        closeB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                disconnectFromServer();
            }
        });

        // Close the application when Quit is clicked.
        quitB.addActionListener(new ActionListener() {

            @Override
            public void actionPerformed(ActionEvent e) {
                exitApplication();
            }
        });

        // Close the connection when the window's X is clicked.
        addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        // Center the window on the screen.
        setLocationRelativeTo(null);

        // Show the window only after every component has been added.
        setVisible(true);
    }

    // Pass a chat message or #command to the client.
    public void send(String message) {

        // Ignore empty input so charAt(0) in ChatClient remains safe.
        if (message == null || message.trim().isEmpty()) {
            messageTxF.requestFocusInWindow();

        } else if (client == null || client.isConnected() == false) {
            display("Connect to the server first.");

        } else {
            client.handleMessageFromClientUI(message);
            messageTxF.setText("");
            messageTxF.requestFocusInWindow();
        }
    }

    // Replace the visible list with the filenames from the server.
    @Override
    public void showServerFiles(String[] filenames) {

        // Server responses arrive on a background thread.
        // Update Swing controls on Swing's event thread.
        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {

                // Remove the previous filenames.
                serverFileModel.clear();

                // Add the filenames from the latest response.
                for (int i = 0; i < filenames.length; i++) {
                    serverFileModel.addElement(filenames[i]);
                }
            }
        });
    }

    // Display messages safely on Swing's event thread.
    @Override
    public void display(String message) {

        SwingUtilities.invokeLater(new Runnable() {

            @Override
            public void run() {
                messageList.insert(message + "\n", 0);
            }
        });
    }

    // Create the client and connect to the server.
    public void connectToServer(
            String host, int port, String userName) {

        try {
            System.out.println(
                    "User Name as of C2Server:" + userName);

            client = new ChatClient(
                    host, port, this, userName);

            // Clear filenames from any previous server connection.
            serverFileModel.clear();

            display("Connected to " + host + ":" + port);

        } catch (IOException exception) {
            // Keep the window open so the user can try again.
            display(
                    "Could not connect: "
                    + exception.getMessage());
        }
    }

    // Disconnect from the server without closing the window.
    private void disconnectFromServer() {

        if (client == null || client.isConnected() == false) {
            display("You are not connected.");

        } else {
            try {
                client.closeConnection();
                serverFileModel.clear();

                display("Disconnected from the server.");

            } catch (IOException ex) {
                display(
                        "Could not disconnect: "
                        + ex.getMessage());
            }
        }
    }

    // Close the network connection and exit the application.
    private void exitApplication() {

        if (client != null) {
            try {
                client.closeConnection();

            } catch (IOException ex) {
                System.out.println(
                        "Error while closing connection: "
                        + ex.getMessage());
            }
        }

        dispose();
        System.exit(0);
    }

    // Give each button matching text, padding, and color.
    private void styleButton(JButton button, Color background) {

        button.setBackground(background);
        button.setForeground(Color.WHITE);

        button.setFont(
                new Font("SansSerif", Font.BOLD, 13));

        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(
                                background.darker()),
                        BorderFactory.createEmptyBorder(
                                8, 12, 8, 12)));
    }
}