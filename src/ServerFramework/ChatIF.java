package ServerFramework;

/**
 * This interface implements the abstract method used to display objects onto
 * the client or server UIs.
 */
public interface ChatIF {

    //Method that when overridden is used to display objects onto a UI.
    public abstract void display(String message);

    // Provide a default way to display server filenames.
    // This allows ClientConsole to keep working without changes.
    default void showServerFiles(String[] filenames) {

        if (filenames.length == 0) {
            display("No files are available on the server.");
        } else {
            for (int i = 0; i < filenames.length; i++) {
                display(filenames[i]);
            }
        }
    }
}
