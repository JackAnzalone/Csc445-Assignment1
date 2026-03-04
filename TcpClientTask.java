public class TcpClientTask extends Thread{
    private String[] host;
    private int[] port;

    TcpClientTask(String[] targets, int[] port) {
        this.host = targets;
        this.port = port;
    }

    public void run() {
        TcpClient clientService = new TcpClient(this.host, this.port);
        try{
            clientService.run();
        } catch (Exception e) {
            System.err.println("Failed to run client service");
        }

    }
}
