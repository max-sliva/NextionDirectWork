import jssc.SerialPort;
import jssc.SerialPortEvent;
import jssc.SerialPortEventListener;
import jssc.SerialPortException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class NextionDisplay {
    private SerialPort serialPort;
    private String portName;
    private int baudRate;
    private BlockingQueue<String> touchEvents = new LinkedBlockingQueue<>();

    // Constructor
    public NextionDisplay(String portName, int baudRate) {
        this.portName = portName;
        this.baudRate = baudRate;
    }

    // Connect to Nextion display
    public boolean connect() {
        serialPort = new SerialPort(portName);

        try {
            serialPort.openPort();
            serialPort.setParams(baudRate,
                    SerialPort.DATABITS_8,
                    SerialPort.STOPBITS_1,
                    SerialPort.PARITY_NONE);
            serialPort.setFlowControlMode(SerialPort.FLOWCONTROL_NONE);

            // Add event listener for touch events
            serialPort.addEventListener(new SerialPortEventListener() {
                @Override
                public void serialEvent(SerialPortEvent event) {
                    if (event.isRXCHAR() && event.getEventValue() > 0) {
                        try {
                            byte[] buffer = serialPort.readBytes();
                            processTouchEvents(buffer);
                        } catch (SerialPortException e) {
                            e.printStackTrace();
                        }
                    }
                }
            });

            System.out.println("Connected to Nextion display on " + portName);
            return true;

        } catch (SerialPortException e) {
            System.err.println("Failed to connect: " + e.getMessage());
            return false;
        }
    }

    // Process incoming touch events
    private void processTouchEvents(byte[] buffer) {
        // Nextion touch events typically end with 0xFF 0xFF 0xFF
        for (int i = 0; i < buffer.length; i++) {
            // Touch event format: 0x65 (event type) + page ID + component ID + 0xFF 0xFF 0xFF
            if (buffer[i] == 0x65 && i + 4 < buffer.length) {
                int pageId = buffer[i + 1] & 0xFF;
                int componentId = buffer[i + 2] & 0xFF;

                // Verify end markers
                if (buffer[i + 3] == (byte)0xFF &&
                        buffer[i + 4] == (byte)0xFF &&
                        buffer[i + 5] == (byte)0xFF) {

                    String event = String.format("Touch: Page=%d, Component=%d",
                            pageId, componentId);
                    touchEvents.offer(event);
                    System.out.println(event);
                }
                i += 5; // Skip processed bytes
            }
        }
    }

    // Send command to Nextion (append 0xFF 0xFF 0xFF terminator)
    public void sendCommand(String command) {
        if (serialPort == null || !serialPort.isOpened()) {
            System.err.println("Serial port not connected");
            return;
        }

        try {
            // Convert command string to bytes and add termination
            byte[] cmdBytes = command.getBytes("US-ASCII");
            byte[] fullCommand = new byte[cmdBytes.length + 3];
            System.arraycopy(cmdBytes, 0, fullCommand, 0, cmdBytes.length);
            fullCommand[cmdBytes.length] = (byte)0xFF;
            fullCommand[cmdBytes.length + 1] = (byte)0xFF;
            fullCommand[cmdBytes.length + 2] = (byte)0xFF;

            serialPort.writeBytes(fullCommand);
            System.out.println("Sent command: " + command);

        } catch (Exception e) {
            System.err.println("Failed to send command: " + e.getMessage());
        }
    }

    // Set text of a text component
    public void setText(String componentName, String text) {
        String command = componentName + ".txt=\"" + text + "\"";
        sendCommand(command);
    }

    // Set value of a numeric component (progress bar, etc.)
    public void setValue(String componentName, int value) {
        String command = componentName + ".val=" + value;
        sendCommand(command);
    }

    // Change page
    public void changePage(String pageName) {
        String command = "page " + pageName;
        sendCommand(command);
    }

    // Set background color (in hex)
    public void setBackgroundColor(String componentName, String hexColor) {
        String command = componentName + ".bco=" + hexColor;
        sendCommand(command);
    }

    // Set font color (in hex)
    public void setFontColor(String componentName, String hexColor) {
        String command = componentName + ".pco=" + hexColor;
        sendCommand(command);
    }

    // Get touch event (non-blocking)
    public String getTouchEvent() {
        return touchEvents.poll();
    }

    // Wait for touch event (blocking)
    public String waitForTouchEvent() throws InterruptedException {
        return touchEvents.take();
    }

    // Disconnect
    public void disconnect() {
        if (serialPort != null && serialPort.isOpened()) {
            try {
                serialPort.removeEventListener();
                serialPort.closePort();
                System.out.println("Disconnected from Nextion display");
            } catch (SerialPortException e) {
                e.printStackTrace();
            }
        }
    }
}