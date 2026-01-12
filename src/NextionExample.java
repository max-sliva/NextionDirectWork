public class NextionExample {
    public static void main(String[] args) {
        // Adjust port name according to your system
        // Windows: "COM3", Linux: "/dev/ttyUSB0", Mac: "/dev/tty.usbserial"
        NextionDisplay display = new NextionDisplay("COM5", 9600);

        try {
            // Connect to display
            if (!display.connect()) {
                System.exit(1);
            }

            // Wait a moment for initialization
            Thread.sleep(2000);

            // Example 1: Change to specific page
            display.changePage("main");
            Thread.sleep(100);

            // Example 2: Update text components
            display.setText("t0", "11");
            display.setText("tStatus", "System Ready");

            // Example 3: Update numeric values
            display.setValue("nProgress", 75);
            display.setValue("j0", 50); // Set gauge value

            // Example 4: Change colors
            display.setBackgroundColor("b0", "63488"); // Red color
            display.setFontColor("tTitle", "65535"); // Yellow color

            // Example 5: Set visibility
            display.sendCommand("vis b0,1"); // Show button
            display.sendCommand("vis b2,0"); // Hide button

            // Example 6: Set brightness
            display.sendCommand("dim=50"); // Set brightness to 50%

            // Listen for touch events for 30 seconds
            System.out.println("Listening for touch events (30 seconds)...");
            long endTime = System.currentTimeMillis() + 30000;

            while (System.currentTimeMillis() < endTime) {
                String touchEvent = display.getTouchEvent();
                if (touchEvent != null) {
                    System.out.println("Event received: " + touchEvent);

                    // Example response to touch
                    if (touchEvent.contains("Page=0, Component=1")) {
                        display.setText("tStatus", "Button 1 Pressed");
                    }
                }
                Thread.sleep(100);
            }

        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            display.disconnect();
        }
    }
}