
package com.weddingphotofinder.automation.ui;

import com.weddingphotofinder.automation.auth.AuthClient;
import com.weddingphotofinder.automation.auth.LoginResponse;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class LoginFrame extends JFrame {

    private final AuthClient authClient;
    private final Consumer<LoginResponse> onLoginSuccess;

    private final JTextField emailField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JLabel statusLabel;

    public LoginFrame(
            AuthClient authClient,
            Consumer<LoginResponse> onLoginSuccess
    ) {
        this.authClient = authClient;
        this.onLoginSuccess = onLoginSuccess;

        setTitle("Wedding Photo Finder - Photographer Login");
        setSize(420, 280);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 5, 8, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel(
                "Photographer Login",
                SwingConstants.CENTER
        );
        titleLabel.setFont(new Font("Arial", Font.BOLD, 21));

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        panel.add(titleLabel, gbc);

        gbc.gridwidth = 1;

        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Email:"), gbc);

        emailField = new JTextField(22);
        gbc.gridx = 1;
        panel.add(emailField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Password:"), gbc);

        passwordField = new JPasswordField(22);
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        loginButton = new JButton("Login");
        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 2;
        panel.add(loginButton, gbc);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        gbc.gridy = 4;
        panel.add(statusLabel, gbc);

        add(panel);

        loginButton.addActionListener(event -> performLogin());
        getRootPane().setDefaultButton(loginButton);
    }

    private void performLogin() {

        String email = emailField.getText().trim();
        char[] passwordCharacters = passwordField.getPassword();

        if (email.isBlank() || passwordCharacters.length == 0) {
            statusLabel.setText("Enter your email and password.");
            return;
        }

        String password = new String(passwordCharacters);

        java.util.Arrays.fill(passwordCharacters, '\0');
        passwordField.setText("");

        loginButton.setEnabled(false);
        statusLabel.setText("Authenticating...");

        SwingWorker<LoginResponse, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected LoginResponse doInBackground() throws Exception {
                        return authClient.login(email, password);
                    }

                    @Override
                    protected void done() {
                        try {
                            LoginResponse response = get();

                            statusLabel.setText(
                                    "Welcome, " + response.fullName()
                            );

                            dispose();
                            onLoginSuccess.accept(response);

                        } catch (Exception exception) {
                            loginButton.setEnabled(true);

                            Throwable cause = exception.getCause();

                            String message = cause != null
                                    ? cause.getMessage()
                                    : exception.getMessage();

                            statusLabel.setText("Login failed.");

                            JOptionPane.showMessageDialog(
                                    LoginFrame.this,
                                    message,
                                    "Authentication Error",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    }
                };

        worker.execute();
    }
}
