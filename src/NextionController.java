import com.fazecast.jSerialComm.SerialPort;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;

public class NextionController extends JFrame {
    private SerialPort serialPort;
    private JTextArea logArea;
    private JButton connectBtn, sendBtn;
    private JTextField cmdField;

    public NextionController() {
        setTitle("Nextion Display Controller");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(600, 400);
        setLayout(new BorderLayout());

        // UI Components
        JPanel topPanel = new JPanel(new FlowLayout());
        connectBtn = new JButton("Connect to Nextion");
        cmdField = new JTextField(20);
        cmdField.setText("page 0"); // Example command
        sendBtn = new JButton("Send Command");
        topPanel.add(connectBtn);
        topPanel.add(new JLabel("Command:"));
        topPanel.add(cmdField);
        topPanel.add(sendBtn);

        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // Event Listeners
        connectBtn.addActionListener(this::connectToNextion);
        sendBtn.addActionListener(this::sendCommand);

        setLocationRelativeTo(null);
    }

    // 🔌 Connect to the Nextion (auto-detect or let user choose)
    private void connectToNextion(ActionEvent e) {
        SerialPort[] ports = SerialPort.getCommPorts();
        if (ports.length == 0) {
            log("❌ No serial ports found!");
            return;
        }

        // Simple: connect to first port (or improve with dialog)
        serialPort = ports[0]; // ⚠️ In production, let user pick from list!
        serialPort.setComPortParameters(9600, 8, 1, 0); // Baud=9600, 8N1
        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 100, 0);

        if (serialPort.openPort()) {
            log("✅ Connected to: " + serialPort.getSystemPortName());
            connectBtn.setEnabled(false);
            sendBtn.setEnabled(true);
        } else {
            log("❌ Failed to open port: " + serialPort.getSystemPortName());
        }
    }

    // 📤 Send command to Nextion (adds required 3x 0xFF terminator)
    private void sendCommand(ActionEvent e) {
        if (serialPort == null || !serialPort.isOpen()) {
            log("⚠️ Not connected to Nextion!");
            return;
        }

        String cmd = cmdField.getText().trim();
        if (cmd.isEmpty()) return;

        try {
            // Nextion expects command + 0xFF 0xFF 0xFF
            byte[] cmdBytes = cmd.getBytes("US-ASCII");
            byte[] fullCommand = new byte[cmdBytes.length + 3];
            System.arraycopy(cmdBytes, 0, fullCommand, 0, cmdBytes.length);
            fullCommand[cmdBytes.length] = (byte)0xFF;
            fullCommand[cmdBytes.length + 1] = (byte)0xFF;
            fullCommand[cmdBytes.length + 2] = (byte)0xFF;

//            serialPort.writeBytes(fullCommand);
            int bytesWritten = serialPort.writeBytes(fullCommand, fullCommand.length);
            log("➡️ Sent (" + bytesWritten + "B): '" + cmd + "'");
        } catch (Exception ex) {
            log("❌ Send error: " + ex.getMessage());
        }
    }

    // 📝 Helper: log to UI
    private void log(String msg) {
        SwingUtilities.invokeLater(() -> {
            logArea.append("[" + java.time.LocalTime.now() + "] " + msg + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // 🧹 Cleanup
    @Override
    public void dispose() {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
        }
        super.dispose();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new NextionController().setVisible(true));
    }
}