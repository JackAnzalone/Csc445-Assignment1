
public class TcpServerTask extends Thread{
    private int port;

    TcpServerTask(int port) {
        this.port = port;
    }

    public void run() {
        TcpServer tcpServer = new TcpServer(this.port);
        try {
            tcpServer.runService();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
