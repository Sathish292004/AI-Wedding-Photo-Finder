
package com.weddingphotofinder.automation.ui;

import com.weddingphotofinder.automation.event.EventResponse;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

public class EventSelectionFrame extends JFrame {

    private final JComboBox<EventResponse> eventComboBox;
    private final JButton selectButton;
    private final JLabel statusLabel;

    private final Consumer<EventResponse> onEventSelected;

    public EventSelectionFrame(
            List<EventResponse> events,
            Consumer<EventResponse> onEventSelected
    ) {
        this.onEventSelected = onEventSelected;

        setTitle("Wedding Photo Finder - Select Event");
        setSize(500, 250);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(
                BorderFactory.createEmptyBorder(25, 30, 25, 30)
        );

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 5, 10, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel titleLabel = new JLabel(
                "Select Wedding Event",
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
        panel.add(new JLabel("Available Events:"), gbc);

        eventComboBox = new JComboBox<>(
                events.toArray(new EventResponse[0])
        );

        gbc.gridx = 1;
        panel.add(eventComboBox, gbc);

        selectButton = new JButton("Select Event");

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        panel.add(selectButton, gbc);

        statusLabel = new JLabel("Choose an event to continue.");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);

        gbc.gridy = 3;
        panel.add(statusLabel, gbc);

        add(panel);

        selectButton.setEnabled(!events.isEmpty());

        if (events.isEmpty()) {
            statusLabel.setText("No wedding events found.");
        }

        selectButton.addActionListener(event -> selectEvent());
    }

    private void selectEvent() {

        EventResponse selectedEvent =
                (EventResponse) eventComboBox.getSelectedItem();

        if (selectedEvent == null) {
            statusLabel.setText("Please select a wedding event.");
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Start automatic photo monitoring for:\n\n"
                        + selectedEvent.eventName()
                        + "\n"
                        + selectedEvent.eventDate(),
                "Confirm Event",
                JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {
            dispose();
            onEventSelected.accept(selectedEvent);
        }
    }
}
