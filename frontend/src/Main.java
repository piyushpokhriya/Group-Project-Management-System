import auth.LoginFrame;
import components.UITheme;

import javax.swing.SwingUtilities;

// Entry point of the GPMS application
public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            UITheme.applyTheme();

            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);

        });
    }
}