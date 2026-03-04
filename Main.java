import java.io.IOException;
import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        if(args.length < 1) {
            System.out.println("Missing Argument: java Main <gee|pi|laptop>");
            return;
        }

        String role = args[0];

        Map<String, String> ipMap = new HashMap<>();
        ipMap.put("gee", "129.3.20.1");
        ipMap.put("pi", "129.3.20.26");
        ipMap.put("laptop", "127.0.0.1");
        //"192.168.1.107"

        Map<String, Integer> portMap = new HashMap<>();
        portMap.put("gee", 2689);
        portMap.put("pi", 2691);
        portMap.put("laptop", 2692);

        if (!ipMap.containsKey(role)) {
            System.out.println("Unknown role: " + role);
            return;
        }

        Thread tcpServer = new TcpServerTask(portMap.get(role));
        tcpServer.start();

        System.out.println("Running as: "+role+" on port "+portMap.get(role));
        Thread.sleep(5000);
        System.out.println("starting client");

        String[] targetIps = {"", ""};
        int[] targetPorts = {0, 0};
        if(role.equals("gee")) {
            targetIps[0] = ipMap.get("laptop");
            targetIps[1] = ipMap.get("pi");
            targetPorts[0] = portMap.get("laptop");
            targetPorts[1] = portMap.get("pi");
            TcpClientTask tcpClient = new TcpClientTask(targetIps, targetPorts);
            tcpClient.start();
        } else if(role.equals("pi")) {
            targetIps[0] = ipMap.get("gee");
            targetIps[1] = ipMap.get("laptop");
            targetPorts[0] = portMap.get("gee");
            targetPorts[1] = portMap.get("laptop");
            TcpClientTask tcpClient = new TcpClientTask(targetIps, targetPorts);
            tcpClient.start();
        } else if(role.equals("laptop")) {
            targetIps[0] = "127.0.0.1"; //pi
            targetIps[1] = "127.0.0.1"; //gee
            targetPorts[0] = portMap.get("pi");
            targetPorts[1] = portMap.get("gee");
            TcpClientTask tcpClient = new TcpClientTask(targetIps, targetPorts);
            tcpClient.start();
        }
    }
}