import jssc.SerialPort;
import jssc.SerialPortException;
import jssc.SerialPortEventListener;
import jssc.SerialPortEvent;

public class NextionTouchJSSC {

    private static SerialPort serialPort;
    private static final byte[] buffer = new byte[7];
    private static int index = 0;

    public static void main(String[] args) {
        // Replace with your port: e.g., "COM3" (Windows), "/dev/ttyUSB0" (Linux/RPi)
        String portName = "COM5";  // ⚠️ CHANGE THIS
        int baudRate = 9600;               // ⚠️ Match your Nextion's baud (often 9600 or 921600)

        serialPort = new SerialPort(portName);

        try {
            // Open port
            serialPort.openPort();
            serialPort.setParams(
                    baudRate,
                    SerialPort.DATABITS_8,
                    SerialPort.STOPBITS_1,
                    SerialPort.PARITY_NONE
            );

            // Optional: set timeouts
            serialPort.setFlowControlMode(SerialPort.FLOWCONTROL_NONE);
            serialPort.setEventsMask(SerialPort.MASK_RXCHAR); // enable receive event

            // Add listener
            serialPort.addEventListener(new SerialPortEventListener() {
                @Override
                public void serialEvent(SerialPortEvent event) {
                    if (event.isRXCHAR()) {
                        try {
                            byte[] data = serialPort.readBytes(event.getEventValue());

                            for (byte b : data) {
                                buffer[index++] = b;

                                // Check for complete 7-byte touch packet: 65 xx yy zz FF FF FF
                                if (index == 7) {
                                    if (buffer[0] == (byte) 0x65 &&
                                            buffer[4] == (byte) 0xFF &&
                                            buffer[5] == (byte) 0xFF &&
                                            buffer[6] == (byte) 0xFF) {

                                        int pageId = Byte.toUnsignedInt(buffer[1]);
                                        int compId = Byte.toUnsignedInt(buffer[2]);
                                        int eventType = Byte.toUnsignedInt(buffer[3]); // 1=pressed, 0=released

                                        System.out.printf(
                                                "👉 Touch Event → Page=%d | Component=%d | %s%n",
                                                pageId, compId, eventType == 1 ? "PRESSED" : "RELEASED"
                                        );
                                    }
                                    // Reset buffer index
                                    index = 0;
                                } else if (index > 7) {
                                    // Resync: search for next 0x65 if buffer overflow
                                    index = 0; // simple reset; better: scan backward for 0x65
                                }
                            }
                        } catch (SerialPortException e) {
                            System.err.println("Read error: " + e);
                        }
                    }
                }
            });

            System.out.println("✅ Listening for Nextion touch events on " + portName + " @ " + baudRate + " baud...");
            System.out.println("Press Ctrl+C to exit.");

            // Keep app running
            Thread.currentThread().join(); // or use while(true) + sleep

        } catch (Exception e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (serialPort != null && serialPort.isOpened()) {
                try {
                    serialPort.removeEventListener();
                    serialPort.closePort();
                } catch (SerialPortException ignored) {}
            }
        }
    }

    // Optional helper: send command to Nextion (e.g., "page 0")
    public static void sendCommand(String cmd) {
        try {
            // Nextion expects 3×0xFF termination
            byte[] cmdBytes = cmd.getBytes("US-ASCII");
            byte[] fullCommand = new byte[cmdBytes.length + 3];
            System.arraycopy(cmdBytes, 0, fullCommand, 0, cmdBytes.length);
            fullCommand[cmdBytes.length] = (byte)0xFF;
            fullCommand[cmdBytes.length + 1] = (byte)0xFF;
            fullCommand[cmdBytes.length + 2] = (byte)0xFF;

            serialPort.writeBytes(fullCommand);
            System.out.println("→ Sent: " + cmd);
        } catch (Exception e) {
            System.err.println("Send failed: " + e);
        }
    }
}